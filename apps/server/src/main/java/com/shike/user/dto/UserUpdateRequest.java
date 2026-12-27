package com.shike.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
        @NotBlank(message = "昵称不能为空")
        @Size(max = 32, message = "昵称最多 32 个字符")
        String nickname
) {
}
