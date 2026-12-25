package com.shike.consult;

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
    public LlmClient llmClient(LlmProperties properties, RestClient.Builder restClientBuilder) {
        String mode = properties.getMode() == null
                ? "auto"
                : properties.getMode().trim().toLowerCase(Locale.ROOT);

        if ("mock".equals(mode)) {
            log.warn("AI 营养师使用 mock 实现（app.llm.mode=mock）");
            return new MockLlmClient();
        }

        if ("deepseek".equals(mode) || ("auto".equals(mode) && properties.deepSeekConfigured())) {
            if (!properties.deepSeekConfigured()) {
                throw new IllegalStateException("app.llm.mode=deepseek，但未配置 LLM_API_KEY");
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
            log.info("AI 营养师使用 DeepSeek 兼容接口，模型：{}", properties.getModel());
            return new DeepSeekLlmClient(restClient, properties);
        }

        if (!"auto".equals(mode)) {
            throw new IllegalStateException("未知的 app.llm.mode: " + properties.getMode());
        }

        log.warn("未配置 LLM_API_KEY，AI 营养师回退到 mock 实现");
        return new MockLlmClient();
    }
}
