package com.shike.admin.dto;

import jakarta.validation.constraints.NotNull;

public record ChangelogPublishRequest(
        @NotNull(message = "发布状态不能为空")
        Integer published
) {
}
