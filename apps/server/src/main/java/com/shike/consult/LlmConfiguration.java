package com.shike.consult;

import com.shike.admin.config.SystemConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.util.Locale;

@Slf4j
@Configuration
public class LlmConfiguration {

    @Bean
    public LlmClient llmClient(
            LlmProperties properties,
            RestClient.Builder restClientBuilder,
            SystemConfigService systemConfigService
    ) {
        String mode = properties.getMode() == null
                ? "auto"
                : properties.getMode().trim().toLowerCase(Locale.ROOT);

        if (!"mock".equals(mode) && !"deepseek".equals(mode) && !"auto".equals(mode)) {
            throw new IllegalStateException("未知的 app.llm.mode: " + properties.getMode());
        }

        String baseUrl = properties.getBaseUrl();
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalStateException("app.llm.base-url 不能为空");
        }
        if (properties.getModel() == null || properties.getModel().isBlank()) {
            throw new IllegalStateException("app.llm.model 不能为空");
        }

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        int timeoutMillis = Math.max(1, properties.getTimeoutSeconds()) * 1000;
        requestFactory.setConnectTimeout(timeoutMillis);
        requestFactory.setReadTimeout(timeoutMillis);

        RestClient restClient = restClientBuilder
                .baseUrl(baseUrl.trim())
                .requestFactory(requestFactory)
                .build();
        DeepSeekLlmClient deepSeekClient = new DeepSeekLlmClient(restClient, properties, systemConfigService);
        MockLlmClient mockClient = new MockLlmClient();

        log.info("AI 营养师使用 {} 模式，模型默认：{}", mode, properties.getModel());
        return new ConfigAwareLlmClient(properties, systemConfigService, deepSeekClient, mockClient);
    }
}
