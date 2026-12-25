package com.shike.admin.dto;

import java.time.OffsetDateTime;

public record ChangelogItem(
        Long id,
        String version,
        String title,
        String content,
        String tags,
        Integer published,
        OffsetDateTime createdAt
) {
}
