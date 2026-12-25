package com.shike.consult;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.shike.admin.config.SystemConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;

@Slf4j
public class DeepSeekLlmClient implements LlmClient {

    private final RestClient restClient;
    private final LlmProperties properties;
    private final SystemConfigService systemConfigService;

    public DeepSeekLlmClient(RestClient restClient, LlmProperties properties) {
        this(restClient, properties, null);
    }

    public DeepSeekLlmClient(
            RestClient restClient,
            LlmProperties properties,
            SystemConfigService systemConfigService
    ) {
        this.restClient = restClient;
        this.properties = properties;
        this.systemConfigService = systemConfigService;
    }

    @Override
    public LlmResult chat(String systemPrompt, String userPrompt) {
        String model = resolveModel();
        String apiKey = resolveApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new LlmException("AI 服务密钥未配置");
        }
        String endpoint = resolveBaseUrl() + "/chat/completions";
        ChatRequest request = new ChatRequest(
                model,
                List.of(
                        new ChatMessage("system", systemPrompt),
                        new ChatMessage("user", userPrompt)
                ),
                properties.getTemperature(),
                resolveMaxTokens(),
                false
        );

        ChatResponse response;
        try {
            response = restClient.post()
                    .uri(endpoint)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(ChatResponse.class);
        } catch (RestClientResponseException exception) {
            log.warn("DeepSeek request failed: HTTP {}", exception.getStatusCode().value());
            throw new LlmException("AI 服务返回异常状态", exception);
        } catch (RestClientException exception) {
            log.warn("DeepSeek request failed: {}", exception.getMessage());
            throw new LlmException("AI 服务暂时不可用", exception);
        }

        if (response == null || response.choices() == null || response.choices().isEmpty()) {
            throw new LlmException("AI 服务未返回候选回答");
        }
        Choice firstChoice = response.choices().get(0);
        String answer = firstChoice.message() == null ? null : firstChoice.message().content();
        if (answer == null || answer.isBlank()) {
            throw new LlmException("AI 服务返回了空回答");
        }

        Usage usage = response.usage();
        String returnedModel = response.model() == null || response.model().isBlank()
                ? model
                : response.model();
        return new LlmResult(
                answer.trim(),
                returnedModel,
                usage == null ? null : usage.promptTokens(),
                usage == null ? null : usage.completionTokens()
        );
    }

    private String configValue(String key) {
        if (systemConfigService == null) {
            return null;
        }
        return systemConfigService.get(key);
    }

    private String resolveBaseUrl() {
        String configured = configValue("llm.base-url");
        String base = configured == null || configured.isBlank()
                ? properties.getBaseUrl()
                : configured.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base;
    }

    private String resolveModel() {
        String configured = configValue("llm.model");
        return configured == null || configured.isBlank()
                ? properties.getModel()
                : configured.trim();
    }

    private String resolveApiKey() {
        String configured = configValue("llm.api-key");
        return configured == null || configured.isBlank()
                ? properties.getApiKey()
                : configured;
    }

    private int resolveMaxTokens() {
        if (systemConfigService != null) {
            return Math.max(1, systemConfigService.getInt("llm.max-tokens", properties.getMaxTokens()));
        }
        return properties.getMaxTokens();
    }

    private record ChatRequest(
            String model,
            List<ChatMessage> messages,
            double temperature,
            @JsonProperty("max_tokens") int maxTokens,
            boolean stream
    ) {
    }

    private record ChatMessage(String role, String content) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ChatResponse(
            String model,
            List<Choice> choices,
            Usage usage
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Choice(Message message) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Message(String content) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Usage(
            @JsonProperty("prompt_tokens") Integer promptTokens,
            @JsonProperty("completion_tokens") Integer completionTokens
    ) {
    }
}
