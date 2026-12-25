package com.shike.consult;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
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

    public DeepSeekLlmClient(RestClient restClient, LlmProperties properties) {
        this.restClient = restClient;
        this.properties = properties;
    }

    @Override
    public LlmResult chat(String systemPrompt, String userPrompt) {
        ChatRequest request = new ChatRequest(
                properties.getModel(),
                List.of(
                        new ChatMessage("system", systemPrompt),
                        new ChatMessage("user", userPrompt)
                ),
                properties.getTemperature(),
                properties.getMaxTokens(),
                false
        );

        ChatResponse response;
        try {
            response = restClient.post()
                    .uri("/chat/completions")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey())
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
        String model = response.model() == null || response.model().isBlank()
                ? properties.getModel()
                : response.model();
        return new LlmResult(
                answer.trim(),
                model,
                usage == null ? null : usage.promptTokens(),
                usage == null ? null : usage.completionTokens()
        );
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
