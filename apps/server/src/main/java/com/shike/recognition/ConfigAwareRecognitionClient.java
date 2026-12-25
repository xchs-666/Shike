package com.shike.recognition;

import com.shike.admin.config.SystemConfigService;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;
import java.util.Locale;

/**
 * 运行时按网络配置选择识别实现，配置修改后无需重启。
 */
public class ConfigAwareRecognitionClient implements DishRecognitionClient {

    private final RecognitionProperties properties;
    private final SystemConfigService systemConfigService;
    private final BaiduDishRecognitionClient baiduClient;
    private final MockRecognitionClient mockClient = new MockRecognitionClient();

    public ConfigAwareRecognitionClient(
            RecognitionProperties properties,
            StringRedisTemplate redisTemplate,
            SystemConfigService systemConfigService
    ) {
        this.properties = properties;
        this.systemConfigService = systemConfigService;
        this.baiduClient = new BaiduDishRecognitionClient(properties, redisTemplate, systemConfigService);
    }

    @Override
    public List<RecognitionCandidate> analyze(byte[] image, int topNum) {
        return useMock() ? mockClient.analyze(image, topNum) : baiduClient.analyze(image, topNum);
    }

    @Override
    public boolean isMock() {
        return useMock();
    }

    private boolean useMock() {
        String mode = properties.getMode() == null
                ? "auto"
                : properties.getMode().trim().toLowerCase(Locale.ROOT);
        if ("mock".equals(mode)) {
            return true;
        }
        if ("baidu".equals(mode)) {
            return false;
        }
        return !baiduKeysConfigured();
    }

    private boolean baiduKeysConfigured() {
        String apiKey = configuredOrDefault("baidu.api-key", properties.getBaidu().getApiKey());
        String secretKey = configuredOrDefault("baidu.secret-key", properties.getBaidu().getSecretKey());
        return apiKey != null && !apiKey.isBlank() && secretKey != null && !secretKey.isBlank();
    }

    private String configuredOrDefault(String key, String fallback) {
        if (systemConfigService == null) {
            return fallback;
        }
        String value = systemConfigService.get(key);
        return value == null || value.isBlank() ? fallback : value;
    }
}
