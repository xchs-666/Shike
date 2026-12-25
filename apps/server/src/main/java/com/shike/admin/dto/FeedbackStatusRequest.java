package com.shike.admin.dto;

import com.shike.admin.feedback.FeedbackStatus;
import jakarta.validation.constraints.NotNull;

public record FeedbackStatusRequest(
        @NotNull(message = "状态不能为空")
        FeedbackStatus status
) {
}
