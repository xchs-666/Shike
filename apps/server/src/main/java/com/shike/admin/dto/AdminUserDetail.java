package com.shike.admin.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record AdminUserDetail(
        Long id,
        String username,
        String nickname,
        String avatarUrl,
        String role,
        Integer status,
        OffsetDateTime lastLoginAt,
        OffsetDateTime lastActiveAt,
        OffsetDateTime createdAt,
        Integer gender,
        LocalDate birthDate,
        BigDecimal heightCm,
        BigDecimal weightKg,
        Integer activityLevel,
        Integer goalType,
        long recordCount,
        long feedbackCount,
        long consultCount,
        boolean online,
        OffsetDateTime lastSeen
) {
}
