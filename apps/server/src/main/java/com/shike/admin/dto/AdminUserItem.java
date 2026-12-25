package com.shike.admin.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record AdminUserItem(
        Long id,
        String username,
        String nickname,
        String avatarUrl,
        String role,
        Integer status,
        Integer gender,
        Integer goalType,
        LocalDate birthDate,
        long recordCount,
        long feedbackCount,
        boolean online,
        OffsetDateTime lastSeen,
        OffsetDateTime lastLoginAt,
        OffsetDateTime createdAt
) {
}
