package com.shike.consult;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class DeepSeekLlmClientTest {

    private MockRestServiceServer server;
    private DeepSeekLlmClient client;

    @BeforeEach
    void setUp() {
        LlmProperties properties = new LlmProperties();
        properties.setBaseUrl("https://api.deepseek.com");
        properties.setApiKey("test-key");
        properties.setModel("deepseek-chat");
        properties.setMaxTokens(800);
        properties.setTemperature(0.3);

        RestClient.Builder builder = RestClient.builder().baseUrl(properties.getBaseUrl());
        server = MockRestServiceServer.bindTo(builder).build();
        client = new DeepSeekLlmClient(builder.build(), properties);
    }

    @Test
    void sendsOpenAiCompatibleRequestAndParsesAnswerAndUsage() {
        server.expect(requestTo("https://api.deepseek.com/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer test-key"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.model").value("deepseek-chat"))
                .andExpect(jsonPath("$.messages[0].role").value("system"))
                .andExpect(jsonPath("$.messages[0].content").value("system prompt"))
                .andExpect(jsonPath("$.messages[1].role").value("user"))
                .andExpect(jsonPath("$.messages[1].content").value("user question"))
                .andExpect(jsonPath("$.max_tokens").value(800))
                .andExpect(jsonPath("$.temperature").value(0.3))
                .andExpect(jsonPath("$.stream").value(false))
                .andRespond(withSuccess("""
                        {
                          "model": "deepseek-chat",
                          "choices": [
                            {
                              "message": {"role": "assistant", "content": "先保证规律进食，再考虑加餐。"},
                              "finish_reason": "stop"
                            }
                          ],
                          "usage": {"prompt_tokens": 120, "completion_tokens": 48}
                        }
                        """, MediaType.APPLICATION_JSON));

        LlmResult result = client.chat("system prompt", "user question");

        assertEquals("先保证规律进食，再考虑加餐。", result.answer());
        assertEquals("deepseek-chat", result.model());
        assertEquals(120, result.promptTokens());
        assertEquals(48, result.completionTokens());
        server.verify();
    }

    @Test
    void mapsUpstreamHttpErrorToLlmException() {
        server.expect(requestTo("https://api.deepseek.com/chat/completions"))
                .andRespond(withStatus(HttpStatus.BAD_GATEWAY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"message\":\"upstream unavailable\"}}"));

        assertThrows(LlmException.class, () -> client.chat("system", "question"));
        server.verify();
    }

    @Test
    void rejectsEmptyAnswer() {
        server.expect(requestTo("https://api.deepseek.com/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices":[{"message":{"content":"  "}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThrows(LlmException.class, () -> client.chat("system", "question"));
        server.verify();
    }
}
