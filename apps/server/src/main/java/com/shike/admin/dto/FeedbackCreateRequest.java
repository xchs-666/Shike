package com.shike.admin.dto;

import com.shike.admin.feedback.FeedbackCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record FeedbackCreateRequest(
        @NotNull(message = "反馈分类不能为空")
        FeedbackCategory category,
        @NotBlank(message = "反馈内容不能为空")
        @Size(min = 1, max = 1000, message = "反馈内容需在 1-1000 字之间")
        String content,
        @Size(max = 128, message = "联系方式不能超过 128 字")
        String contact,
        @Size(max = 9, message = "图片最多上传 9 张")
        List<String> images
) {
}
