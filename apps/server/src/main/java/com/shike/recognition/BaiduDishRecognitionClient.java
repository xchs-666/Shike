package com.shike.recognition;

import com.fasterxml.jackson.databind.JsonNode;
import com.shike.admin.config.SystemConfigService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * 百度菜品识别适配层。按 https://ai.baidu.com/ai-doc/IMAGERECOGNITION/4k3bcxj1m 调用，
 * 只读取 name / probability / has_calorie / calorie，不假设百度会返回宏量营养素。
 */
public class BaiduDishRecognitionClient implements DishRecognitionClient {

    private static final String TOKEN_KEY = "baidu:access_token";

    private final RecognitionProperties properties;
    private final StringRedisTemplate redisTemplate;
    private final RestClient restClient;
    private final SystemConfigService systemConfigService;

    public BaiduDishRecognitionClient(RecognitionProperties properties, StringRedisTemplate redisTemplate) {
        this(properties, redisTemplate, null);
    }

    public BaiduDishRecognitionClient(
            RecognitionProperties properties,
            StringRedisTemplate redisTemplate,
            SystemConfigService systemConfigService
    ) {
        this.properties = properties;
        this.redisTemplate = redisTemplate;
        this.systemConfigService = systemConfigService;

        int timeoutMillis = Math.max(1, properties.getBaidu().getTimeoutSeconds()) * 1000;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(timeoutMillis);
        requestFactory.setReadTimeout(timeoutMillis);
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    @Override
    public List<RecognitionCandidate> analyze(byte[] image, int topNum) {
        if (apiKey().isBlank() || secretKey().isBlank()) {
            throw new RecognitionException(
                    "BAIDU_NOT_CONFIGURED",
                    "百度识别密钥未配置"
            );
        }
        String accessToken = getAccessToken();
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("image", Base64.getEncoder().encodeToString(image));
        form.add("top_num", String.valueOf(Math.max(1, Math.min(5, topNum))));

        URI uri = UriComponentsBuilder.fromUriString(properties.getBaidu().getDishUrl())
                .queryParam("access_token", accessToken)
                .build()
                .encode()
                .toUri();

        JsonNode response;
        try {
            response = restClient.post()
                    .uri(uri)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException exception) {
            throw new RecognitionException(
                    "BAIDU_HTTP_" + exception.getStatusCode().value(),
                    "百度菜品识别接口返回 HTTP " + exception.getStatusCode().value(),
                    exception
            );
        } catch (ResourceAccessException exception) {
            throw new RecognitionException("BAIDU_TIMEOUT", "调用百度菜品识别接口超时或网络不可用", exception);
        }

        if (response == null) {
            throw new RecognitionException("BAIDU_EMPTY_RESPONSE", "百度菜品识别接口返回为空");
        }
        if (response.hasNonNull("error_code")) {
            String errorCode = response.path("error_code").asText();
            if ("110".equals(errorCode) || "111".equals(errorCode)) {
                redisTemplate.delete(TOKEN_KEY);
            }
            throw new RecognitionException(
                    "BAIDU_" + errorCode,
                    response.path("error_msg").asText("百度菜品识别失败")
            );
        }

        List<RecognitionCandidate> candidates = new ArrayList<>();
        for (JsonNode item : response.path("result")) {
            String name = item.path("name").asText("").trim();
            if (name.isEmpty() || "非菜".equals(name)) {
                continue;
            }
            BigDecimal probability = parseDecimal(item.path("probability"));
            if (probability == null) {
                probability = BigDecimal.ZERO;
            }
            BigDecimal calorie = null;
            if (item.path("has_calorie").asBoolean(false)) {
                calorie = parseDecimal(item.path("calorie"));
            }
            candidates.add(new RecognitionCandidate(name, probability, calorie, null, null, null));
            if (candidates.size() >= Math.max(1, Math.min(5, topNum))) {
                break;
            }
        }
        return candidates;
    }

    private String getAccessToken() {
        String cached = redisTemplate.opsForValue().get(TOKEN_KEY);
        if (cached != null && !cached.isBlank()) {
            return cached;
        }

        URI uri = UriComponentsBuilder.fromUriString(properties.getBaidu().getTokenUrl())
                .queryParam("grant_type", "client_credentials")
                .queryParam("client_id", apiKey())
                .queryParam("client_secret", secretKey())
                .build()
                .encode()
                .toUri();

        JsonNode response;
        try {
            response = restClient.post()
                    .uri(uri)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(new byte[0])
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException exception) {
            throw new RecognitionException(
                    "BAIDU_TOKEN_HTTP_" + exception.getStatusCode().value(),
                    "获取百度 API 凭证失败",
                    exception
            );
        } catch (ResourceAccessException exception) {
            throw new RecognitionException("BAIDU_TOKEN_TIMEOUT", "获取百度 API 凭证超时", exception);
        }

        if (response == null || !response.hasNonNull("access_token")) {
            throw new RecognitionException("BAIDU_TOKEN_ERROR", "获取百度 API 凭证失败");
        }

        String accessToken = response.path("access_token").asText();
        long expiresIn = response.path("expires_in").asLong(2592000L);
        long ttlSeconds = Math.max(60L, expiresIn - 300L);
        redisTemplate.opsForValue().set(TOKEN_KEY, accessToken, Duration.ofSeconds(ttlSeconds));
        return accessToken;
    }

    private String apiKey() {
        String configured = configValue("baidu.api-key");
        return configured == null || configured.isBlank()
                ? properties.getBaidu().getApiKey()
                : configured;
    }

    private String secretKey() {
        String configured = configValue("baidu.secret-key");
        return configured == null || configured.isBlank()
                ? properties.getBaidu().getSecretKey()
                : configured;
    }

    private String configValue(String key) {
        if (systemConfigService == null) {
            return null;
        }
        return systemConfigService.get(key);
    }

    private BigDecimal parseDecimal(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        String text = node.asText(null);
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(text.trim());
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
