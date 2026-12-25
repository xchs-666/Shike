package com.shike.consult;

public interface LlmClient {

    LlmResult chat(String systemPrompt, String userPrompt);
}
