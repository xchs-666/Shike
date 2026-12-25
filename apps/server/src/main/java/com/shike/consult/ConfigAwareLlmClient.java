package com.shike.consult;

import com.shike.admin.config.SystemConfigService;

import java.util.Locale;

/**
 * 运行时按网络配置选择 AI 服务实现：管理员在后台修改 llm.* 后无需重启。
 */
public class ConfigAwareLlmClient implements LlmClient {

    private final LlmProperties properties;
    private final SystemConfigService systemConfigService;
    private final LlmClient deepSeekClient;
    private final LlmClient mockClient;

    public ConfigAwareLlmClient(
            LlmProperties properties,
            SystemConfigService systemConfigService,
            LlmClient deepSeekClient,
            LlmClient mockClient
    ) {
        this.properties = properties;
        this.systemConfigService = systemConfigService;
        this.deepSeekClient = deepSeekClient;
        this.mockClient = mockClient;
    }

    @Override
    public LlmResult chat(String systemPrompt, String userPrompt) {
        return useMock() ? mockClient.chat(systemPrompt, userPrompt) : deepSeekClient.chat(systemPrompt, userPrompt);
    }

    private boolean useMock() {
        String mode = properties.getMode() == null
                ? "auto"
                : properties.getMode().trim().toLowerCase(Locale.ROOT);
        if ("mock".equals(mode)) {
            return true;
        }
        if ("deepseek".equals(mode)) {
            return false;
        }
        String apiKey = systemConfigService == null ? null : systemConfigService.get("llm.api-key");
        boolean configured = apiKey != null && !apiKey.isBlank();
        return !configured && !properties.deepSeekConfigured();
    }
}
