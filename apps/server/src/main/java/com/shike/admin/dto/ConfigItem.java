package com.shike.admin.dto;

import java.time.OffsetDateTime;

public record ConfigItem(
        String key,
        String category,
        String description,
        boolean isSecret,
        String value,
        String masked,
        boolean restartRequired,
        OffsetDateTime updatedAt
) {
}
