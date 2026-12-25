package com.shike.consult;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.llm")
public class LlmProperties {

    /**
     * auto: 配置了 API Key 时使用 DeepSeek，否则使用 mock；
     * deepseek: 强制使用 DeepSeek（缺少 Key 时启动失败）；
     * mock: 强制使用 mock。
     */
    private String mode = "auto";

    private String baseUrl = "https://api.deepseek.com";

    private String apiKey = "";

    private String model = "deepseek-chat";

    private int userDailyLimit = 10;

    private int maxTokens = 800;

    private double temperature = 0.3;

    private int timeoutSeconds = 45;

    private String promptVersion = "v0.1";

    public boolean deepSeekConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }
}
