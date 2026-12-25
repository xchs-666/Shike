package com.shike.admin.config;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("system_config")
public class SystemConfig {

    @TableId
    private String configKey;

    private String configValue;
    private String category;
    private String description;
    private Integer isSecret;
    private Long updatedBy;
    private LocalDateTime updatedAt;
}
