package com.shike.admin.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record FeedbackDetailData(
        Long id,
        Long userId,
        String username,
        String nickname,
        String category,
        String content,
        String contact,
        List<String> images,
        String status,
        String reply,
        String repliedByName,
        OffsetDateTime createdAt,
        OffsetDateTime repliedAt,
        OffsetDateTime updatedAt
) {
}
