package com.shike.recognition;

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

    @Bean
    public DishRecognitionClient dishRecognitionClient() {
        String mode = properties.getMode() == null ? "auto" : properties.getMode().trim().toLowerCase(Locale.ROOT);
        if ("mock".equals(mode)) {
            log.warn("图片识别使用 mock 实现（app.recognition.mode=mock）");
            return new MockRecognitionClient();
        }
        if ("baidu".equals(mode) || ("auto".equals(mode) && properties.baiduConfigured())) {
            if (!properties.baiduConfigured()) {
                throw new IllegalStateException(
                        "app.recognition.mode=baidu，但未配置 BAIDU_API_KEY / BAIDU_SECRET_KEY"
                );
            }
            log.info("图片识别使用百度菜品识别 API");
            return new BaiduDishRecognitionClient(properties, redisTemplate);
        }
        if (!"auto".equals(mode)) {
            throw new IllegalStateException("未知的 app.recognition.mode: " + properties.getMode());
        }
        log.warn("未配置 BAIDU_API_KEY / BAIDU_SECRET_KEY，图片识别回退到 mock 实现");
        return new MockRecognitionClient();
    }
}
