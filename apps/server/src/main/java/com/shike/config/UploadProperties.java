package com.shike.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.upload")
public class UploadProperties {

    /** 上传文件保存目录，默认相对于后端进程工作目录。 */
    private String dir = "./data/uploads";

    /** 生成可访问 URL 时使用的公开地址，例如 https://api.example.com。 */
    private String publicBaseUrl = "http://127.0.0.1:8081";

    private long avatarMaxBytes = 5L * 1024 * 1024;
}
