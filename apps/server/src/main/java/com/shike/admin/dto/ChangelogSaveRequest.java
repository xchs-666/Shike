package com.shike.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChangelogSaveRequest(
        @NotBlank(message = "版本号不能为空")
        @Size(max = 32, message = "版本号不能超过 32 字")
        String version,
        @NotBlank(message = "标题不能为空")
        @Size(max = 128, message = "标题不能超过 128 字")
        String title,
        @NotBlank(message = "内容不能为空")
        String content,
        @Size(max = 255, message = "标签不能超过 255 字")
        String tags,
        @NotNull(message = "发布状态不能为空")
        Integer published
) {
}
