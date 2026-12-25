package com.shike.consult;

/**
 * LLM 调用结果。token 统计可能为空（例如 mock）。
 */
public record LlmResult(
        String answer,
        String model,
        Integer promptTokens,
        Integer completionTokens
) {
}
