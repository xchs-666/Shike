package com.shike.consult;

public interface LlmClient {

    String chat(String systemPrompt, String userPrompt);
}
