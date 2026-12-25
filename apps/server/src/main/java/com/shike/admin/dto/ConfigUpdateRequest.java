package com.shike.admin.dto;

import jakarta.validation.constraints.NotNull;

public record ConfigUpdateRequest(
        @NotNull(message = "配置值不能为空")
        String value
) {
}
