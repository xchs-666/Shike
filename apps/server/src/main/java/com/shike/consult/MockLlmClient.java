package com.shike.consult;

/**
 * 未配置 LLM 密钥或显式关闭真实调用时使用的本地 mock。
 */
public class MockLlmClient implements LlmClient {

    @Override
    public LlmResult chat(String systemPrompt, String userPrompt) {
        return new LlmResult(
                "（演示模式）AI 营养师接口已连通。配置 LLM_API_KEY 后会返回基于今日记录的真实建议。",
                "mock",
                null,
                null
        );
    }
}
