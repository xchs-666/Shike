package com.shike.admin.dto;

import java.time.OffsetDateTime;

public record OnlineUserItem(
        Long userId,
        String username,
        String nickname,
        String avatarUrl,
        String role,
        OffsetDateTime lastSeen
) {
}
