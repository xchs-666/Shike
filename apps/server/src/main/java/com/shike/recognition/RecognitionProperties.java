package com.shike.recognition;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.recognition")
public class RecognitionProperties {

    /**
     * auto: 配置了百度密钥时使用百度，否则使用 mock；baidu: 强制百度；mock: 强制 mock。
     */
    private String mode = "auto";
    private int topNum = 5;
    private long maxSizeBytes = 5L * 1024 * 1024;
    private int cacheTtlDays = 7;
    private int userDailyLimit = 30;
    private int globalDailyLimit = 300;
    private Baidu baidu = new Baidu();

    public boolean baiduConfigured() {
        return baidu != null
                && baidu.getApiKey() != null && !baidu.getApiKey().isBlank()
                && baidu.getSecretKey() != null && !baidu.getSecretKey().isBlank();
    }

    @Getter
    @Setter
    public static class Baidu {
        private String apiKey = "";
        private String secretKey = "";
        private String tokenUrl = "https://aip.baidubce.com/oauth/2.0/token";
        private String dishUrl = "https://aip.baidubce.com/rest/2.0/image-classify/v2/dish";
        private int timeoutSeconds = 20;
    }
}
