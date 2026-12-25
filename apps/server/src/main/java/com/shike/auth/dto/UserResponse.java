package com.shike.auth.dto;

import java.time.OffsetDateTime;

public record UserResponse(
        Long id,
        String username,
        String nickname,
        String avatarUrl,
        String role,
        OffsetDateTime createdAt
) {
}
