package com.shike.admin.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record MyFeedbackItem(
        Long id,
        String category,
        String content,
        String contact,
        List<String> images,
        String status,
        String reply,
        OffsetDateTime createdAt,
        OffsetDateTime repliedAt
) {
}
