package com.shike.record;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shike.common.api.ErrorCode;
import com.shike.common.exception.ApiException;
import com.shike.food.FoodLibrary;
import com.shike.food.FoodLibraryMapper;
import com.shike.recognition.RecognitionLog;
import com.shike.recognition.RecognitionLogMapper;
import com.shike.recognition.dto.RecognitionCandidateView;
import com.shike.record.dto.RecordCreateRequest;
import com.shike.record.dto.RecordListData;
import com.shike.record.dto.RecordResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RecordService {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Shanghai");
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final DietRecordMapper dietRecordMapper;
    private final FoodLibraryMapper foodLibraryMapper;
    private final RecognitionLogMapper recognitionLogMapper;
    private final ObjectMapper objectMapper;

    public RecordListData list(Long userId, LocalDate date, int page, int size) {
        LocalDate targetDate = date != null ? date : LocalDate.now(APP_ZONE);
        Page<DietRecord> pageRequest = new Page<>(page, size);
        LambdaQueryWrapper<DietRecord> wrapper = Wrappers.lambdaQuery(DietRecord.class)
                .eq(DietRecord::getUserId, userId)
                .eq(DietRecord::getRecordedDate, targetDate)
                .orderByDesc(DietRecord::getRecordedAt)
                .orderByDesc(DietRecord::getId);
        Page<DietRecord> result = dietRecordMapper.selectPage(pageRequest, wrapper);
        List<RecordResponse> items = result.getRecords().stream()
                .map(this::toResponse)
                .toList();
        return new RecordListData(items, result.getTotal(), page, size);
    }

    @Transactional
    public RecordResponse create(Long userId, RecordCreateRequest request) {
        String clientRequestId = request.clientRequestId().toString();
        DietRecord existing = dietRecordMapper.selectOne(
                Wrappers.lambdaQuery(DietRecord.class)
                        .eq(DietRecord::getUserId, userId)
                        .eq(DietRecord::getClientRequestId, clientRequestId)
        );
        if (existing != null) {
            return toResponse(existing);
        }

        boolean hasFood = request.foodId() != null;
        boolean hasRecognition = request.recognitionId() != null;
        if (hasFood == hasRecognition) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "foodId 与 recognitionId 必须二选一");
        }

        String foodName;
        Long foodId;
        BigDecimal caloriePer100g;
        BigDecimal proteinPer100g;
        BigDecimal carbsPer100g;
        BigDecimal fatPer100g;
        RecognitionLog recognitionLog = null;
        Integer selectedIndex = null;

        if (hasRecognition) {
            recognitionLog = recognitionLogMapper.selectOne(
                    Wrappers.lambdaQuery(RecognitionLog.class)
                            .eq(RecognitionLog::getRecognitionId, request.recognitionId().toString())
                            .eq(RecognitionLog::getUserId, userId)
            );
            if (recognitionLog == null) {
                throw new ApiException(ErrorCode.NOT_FOUND, "识别记录不存在");
            }
            if (!"SUCCESS".equals(recognitionLog.getStatus())) {
                throw new ApiException(ErrorCode.VALIDATION_ERROR, "该识别结果不可用，请重新识别");
            }
            if (request.candidateIndex() == null) {
                throw new ApiException(ErrorCode.VALIDATION_ERROR, "请选择识别候选");
            }
            List<RecognitionCandidateView> candidates = parseCandidates(recognitionLog.getCandidatesJson());
            if (request.candidateIndex() < 0 || request.candidateIndex() >= candidates.size()) {
                throw new ApiException(ErrorCode.VALIDATION_ERROR, "识别候选不存在");
            }
            RecognitionCandidateView candidate = candidates.get(request.candidateIndex());
            if (candidate.caloriePer100g() == null) {
                throw new ApiException(ErrorCode.VALIDATION_ERROR, "该候选缺少热量数据，请手动选择食物");
            }
            foodName = candidate.name();
            foodId = candidate.foodId();
            caloriePer100g = candidate.caloriePer100g();
            proteinPer100g = candidate.proteinPer100g();
            carbsPer100g = candidate.carbsPer100g();
            fatPer100g = candidate.fatPer100g();
            selectedIndex = request.candidateIndex();
        } else {
            FoodLibrary food = foodLibraryMapper.selectById(request.foodId());
            if (food == null || !(Integer.valueOf(1).equals(food.getIsPublic())
                    || userId.equals(food.getCreatedBy()))) {
                throw new ApiException(ErrorCode.NOT_FOUND, "食物不存在");
            }
            foodName = food.getName();
            foodId = food.getId();
            caloriePer100g = food.getCaloriePer100g();
            proteinPer100g = food.getProteinPer100g();
            carbsPer100g = food.getCarbsPer100g();
            fatPer100g = food.getFatPer100g();
        }

        BigDecimal grams = request.grams();
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        DietRecord record = new DietRecord();
        record.setUserId(userId);
        record.setFoodId(foodId);
        record.setRecognitionId(request.recognitionId() != null ? request.recognitionId().toString() : null);
        record.setClientRequestId(clientRequestId);
        record.setFoodName(foodName);
        record.setGrams(grams);
        record.setMealType(request.mealType());
        record.setRecordedAt(request.recordedAt().withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime());
        record.setRecordedDate(request.recordedAt().atZoneSameInstant(APP_ZONE).toLocalDate());
        record.setCaloriePer100g(caloriePer100g);
        record.setProteinPer100g(proteinPer100g);
        record.setCarbsPer100g(carbsPer100g);
        record.setFatPer100g(fatPer100g);
        record.setCalories(scaleNutrition(caloriePer100g, grams));
        record.setProteinG(scaleNutrition(proteinPer100g, grams));
        record.setCarbsG(scaleNutrition(carbsPer100g, grams));
        record.setFatG(scaleNutrition(fatPer100g, grams));
        record.setCreatedAt(now);
        record.setUpdatedAt(now);

        try {
            dietRecordMapper.insert(record);
        } catch (DuplicateKeyException exception) {
            DietRecord duplicate = dietRecordMapper.selectOne(
                    Wrappers.lambdaQuery(DietRecord.class)
                            .eq(DietRecord::getUserId, userId)
                            .eq(DietRecord::getClientRequestId, clientRequestId)
            );
            if (duplicate != null) {
                return toResponse(duplicate);
            }
            throw exception;
        }

        if (recognitionLog != null) {
            recognitionLog.setSelectedCandidateIndex(selectedIndex);
            recognitionLog.setSelectedFoodId(foodId);
            recognitionLog.setUpdatedAt(now);
            recognitionLogMapper.updateById(recognitionLog);
        }
        return toResponse(record);
    }

    private List<RecognitionCandidateView> parseCandidates(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (Exception exception) {
            throw new ApiException(ErrorCode.INTERNAL_ERROR, "识别候选数据损坏");
        }
    }

    private BigDecimal scaleNutrition(BigDecimal per100g, BigDecimal grams) {
        if (per100g == null) {
            return null;
        }
        return per100g.multiply(grams).divide(HUNDRED, 1, RoundingMode.HALF_UP);
    }

    private RecordResponse toResponse(DietRecord record) {
        return new RecordResponse(
                record.getId(),
                record.getFoodId(),
                record.getRecognitionId(),
                record.getFoodName(),
                record.getGrams(),
                record.getMealType(),
                toOffsetDateTime(record.getRecordedAt()),
                record.getRecordedDate(),
                record.getCaloriePer100g(),
                record.getProteinPer100g(),
                record.getCarbsPer100g(),
                record.getFatPer100g(),
                record.getCalories(),
                record.getProteinG(),
                record.getCarbsG(),
                record.getFatG(),
                toOffsetDateTime(record.getCreatedAt())
        );
    }

    private OffsetDateTime toOffsetDateTime(LocalDateTime value) {
        if (value == null) {
            return null;
        }
        return ZonedDateTime.of(value, ZoneOffset.UTC)
                .withZoneSameInstant(APP_ZONE)
                .toOffsetDateTime();
    }
}
