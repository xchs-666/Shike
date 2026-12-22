package com.shike.recognition;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shike.common.api.ErrorCode;
import com.shike.common.exception.ApiException;
import com.shike.food.FoodLibrary;
import com.shike.food.FoodLibraryMapper;
import com.shike.recognition.dto.RecognitionCandidateView;
import com.shike.recognition.dto.RecognitionData;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecognitionService {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final String CACHE_KEY_PREFIX = "recognition:hash:";
    private static final String USER_COUNTER_PREFIX = "recognition:user:";
    private static final String GLOBAL_COUNTER_PREFIX = "recognition:global:";

    private final DishRecognitionClient recognitionClient;
    private final RecognitionProperties properties;
    private final RecognitionLogMapper recognitionLogMapper;
    private final FoodLibraryMapper foodLibraryMapper;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RecognitionData analyze(Long userId, MultipartFile image, int topNum) {
        ImagePayload payload = readImage(image);
        int limit = Math.max(1, Math.min(5, topNum > 0 ? topNum : properties.getTopNum()));
        String cacheKey = CACHE_KEY_PREFIX + payload.sha256();
        long startedAt = System.currentTimeMillis();

        List<RecognitionCandidateView> cachedCandidates = readCache(cacheKey);
        if (cachedCandidates != null) {
            long elapsed = elapsedMs(startedAt);
            String recognitionId = saveLog(
                    userId, payload.sha256(), cachedCandidates, true, "SUCCESS", null, elapsed
            );
            return new RecognitionData(recognitionId, true, false, null, cachedCandidates, recognitionClient.isMock());
        }

        acquireQuota(userId);

        List<RecognitionCandidate> candidates = null;
        RecognitionException failure = null;
        try {
            candidates = recognitionClient.analyze(payload.bytes(), limit);
            if (candidates == null || candidates.isEmpty()) {
                failure = new RecognitionException("NO_CANDIDATE", "未识别到菜品");
            }
        } catch (RecognitionException exception) {
            failure = exception;
        } catch (RuntimeException exception) {
            log.error("Unexpected recognition failure", exception);
            failure = new RecognitionException("RECOGNITION_ERROR", "识别服务异常", exception);
        }

        long elapsed = elapsedMs(startedAt);
        if (failure != null) {
            log.warn("Recognition failed: code={}, message={}", failure.getCode(), failure.getMessage());
            return fallback(userId, payload.sha256(), failure.getCode(), elapsed);
        }

        List<RecognitionCandidateView> views = enrichWithFoodLibrary(candidates, userId);
        writeCache(cacheKey, views);
        String recognitionId = saveLog(userId, payload.sha256(), views, false, "SUCCESS", null, elapsed);
        return new RecognitionData(recognitionId, false, false, null, views, recognitionClient.isMock());
    }

    private RecognitionData fallback(Long userId, String sha256, String errorCode, long elapsed) {
        List<RecognitionCandidateView> empty = List.of();
        String recognitionId = saveLog(userId, sha256, empty, false, "FALLBACK", errorCode, elapsed);
        String reason = "NO_CANDIDATE".equals(errorCode)
                ? "未识别到菜品，请换一张更清晰的照片。"
                : "识别服务暂时不可用，请稍后重试。";
        return new RecognitionData(recognitionId, false, true, reason, empty, recognitionClient.isMock());
    }

    private ImagePayload readImage(MultipartFile image) {
        if (image == null || image.isEmpty()) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "请选择要识别的图片");
        }
        if (image.getSize() > properties.getMaxSizeBytes()) {
            long maxMb = Math.max(1L, properties.getMaxSizeBytes() / (1024 * 1024));
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "图片不能超过 " + maxMb + " MB");
        }
        byte[] bytes;
        try {
            bytes = image.getBytes();
        } catch (IOException exception) {
            throw new ApiException(ErrorCode.INTERNAL_ERROR, "读取图片失败");
        }
        if (!isSupportedImage(bytes)) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "仅支持 JPEG / PNG / WebP 图片");
        }
        return new ImagePayload(bytes, sha256Hex(bytes));
    }

    private boolean isSupportedImage(byte[] bytes) {
        if (bytes == null) {
            return false;
        }
        boolean jpeg = bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF;
        boolean png = bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A;
        boolean webp = bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
        return jpeg || png || webp;
    }

    private List<RecognitionCandidateView> enrichWithFoodLibrary(List<RecognitionCandidate> candidates, Long userId) {
        List<String> names = candidates.stream()
                .map(RecognitionCandidate::name)
                .filter(name -> name != null && !name.isBlank())
                .distinct()
                .toList();
        Map<String, FoodLibrary> libraryByName = new LinkedHashMap<>();
        if (!names.isEmpty()) {
            List<FoodLibrary> foods = foodLibraryMapper.selectList(
                    Wrappers.lambdaQuery(FoodLibrary.class)
                            .in(FoodLibrary::getName, names)
                            .and(wrapper -> wrapper
                                    .eq(FoodLibrary::getIsPublic, 1)
                                    .or()
                                    .eq(FoodLibrary::getCreatedBy, userId))
            );
            for (FoodLibrary food : foods) {
                libraryByName.putIfAbsent(food.getName(), food);
            }
        }

        List<RecognitionCandidateView> views = new ArrayList<>();
        int index = 0;
        for (RecognitionCandidate candidate : candidates) {
            FoodLibrary food = libraryByName.get(candidate.name());
            BigDecimal calorie = candidate.caloriePer100g();
            BigDecimal protein = candidate.proteinPer100g();
            BigDecimal carbs = candidate.carbsPer100g();
            BigDecimal fat = candidate.fatPer100g();
            if (food != null) {
                if (food.getCaloriePer100g() != null) {
                    calorie = food.getCaloriePer100g();
                }
                if (food.getProteinPer100g() != null) {
                    protein = food.getProteinPer100g();
                }
                if (food.getCarbsPer100g() != null) {
                    carbs = food.getCarbsPer100g();
                }
                if (food.getFatPer100g() != null) {
                    fat = food.getFatPer100g();
                }
            }
            views.add(new RecognitionCandidateView(
                    index,
                    candidate.name(),
                    candidate.probability(),
                    calorie,
                    protein,
                    carbs,
                    fat,
                    food != null ? food.getId() : null,
                    food != null
            ));
            index++;
        }
        return views;
    }

    private void acquireQuota(Long userId) {
        String day = LocalDate.now(APP_ZONE).format(DAY_FORMAT);
        String userKey = USER_COUNTER_PREFIX + userId + ":" + day;
        String globalKey = GLOBAL_COUNTER_PREFIX + day;

        Long userCount = redisTemplate.opsForValue().increment(userKey);
        if (userCount != null && userCount == 1L) {
            redisTemplate.expire(userKey, Duration.ofHours(26));
        }
        if (userCount != null && userCount > properties.getUserDailyLimit()) {
            redisTemplate.opsForValue().decrement(userKey);
            throw new ApiException(ErrorCode.RATE_LIMITED, "今日识别次数已用完，请明天再试");
        }

        Long globalCount = redisTemplate.opsForValue().increment(globalKey);
        if (globalCount != null && globalCount == 1L) {
            redisTemplate.expire(globalKey, Duration.ofHours(26));
        }
        if (globalCount != null && globalCount > properties.getGlobalDailyLimit()) {
            redisTemplate.opsForValue().decrement(globalKey);
            redisTemplate.opsForValue().decrement(userKey);
            throw new ApiException(ErrorCode.RATE_LIMITED, "今日识别额度已用完，请明天再试");
        }
    }

    private List<RecognitionCandidateView> readCache(String cacheKey) {
        String json = redisTemplate.opsForValue().get(cacheKey);
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (JsonProcessingException exception) {
            log.warn("Failed to parse cached recognition result, dropping cache key {}", cacheKey);
            redisTemplate.delete(cacheKey);
            return null;
        }
    }

    private void writeCache(String cacheKey, List<RecognitionCandidateView> candidates) {
        try {
            String json = objectMapper.writeValueAsString(candidates);
            redisTemplate.opsForValue().set(cacheKey, json, Duration.ofDays(properties.getCacheTtlDays()));
        } catch (JsonProcessingException exception) {
            log.warn("Failed to cache recognition result", exception);
        }
    }

    private String saveLog(
            Long userId,
            String sha256,
            List<RecognitionCandidateView> candidates,
            boolean cached,
            String status,
            String errorCode,
            long elapsed
    ) {
        String recognitionId = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        RecognitionLog logEntry = new RecognitionLog();
        logEntry.setRecognitionId(recognitionId);
        logEntry.setUserId(userId);
        logEntry.setImageHash(sha256);
        logEntry.setCandidatesJson(candidatesToJson(candidates));
        logEntry.setCached(cached ? 1 : 0);
        logEntry.setStatus(status);
        logEntry.setErrorCode(errorCode);
        logEntry.setLatencyMs((int) Math.min(Integer.MAX_VALUE, elapsed));
        logEntry.setCreatedAt(now);
        logEntry.setUpdatedAt(now);
        recognitionLogMapper.insert(logEntry);
        return recognitionId;
    }

    private String candidatesToJson(List<RecognitionCandidateView> candidates) {
        try {
            return objectMapper.writeValueAsString(candidates);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize recognition candidates", exception);
        }
    }

    private String sha256Hex(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private long elapsedMs(long startedAt) {
        return Math.max(0L, System.currentTimeMillis() - startedAt);
    }

    private record ImagePayload(byte[] bytes, String sha256) {
    }
}
