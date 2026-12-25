package com.shike.recognition;

import com.shike.admin.config.SystemConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.Locale;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class RecognitionConfiguration {

    private final RecognitionProperties properties;
    private final StringRedisTemplate redisTemplate;
    private final SystemConfigService systemConfigService;

    @Bean
    public DishRecognitionClient dishRecognitionClient() {
        String mode = properties.getMode() == null ? "auto" : properties.getMode().trim().toLowerCase(Locale.ROOT);
        if ("mock".equals(mode)) {
            log.warn("图片识别使用 mock 实现（app.recognition.mode=mock）");
        } else if ("baidu".equals(mode)) {
            log.info("图片识别固定使用百度菜品识别 API（密钥以网络配置为准）");
        } else if (!"auto".equals(mode)) {
            throw new IllegalStateException("未知的 app.recognition.mode: " + properties.getMode());
        } else {
            log.info("图片识别使用 auto 模式：按网络配置中的百度密钥自动选择百度或 mock");
        }
        return new ConfigAwareRecognitionClient(properties, redisTemplate, systemConfigService);
    }
}
