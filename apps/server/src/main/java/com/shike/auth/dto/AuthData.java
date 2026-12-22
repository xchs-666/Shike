package com.shike.auth.dto;

import java.time.OffsetDateTime;

public record AuthData(
        String token,
        OffsetDateTime expiresAt,
        UserResponse user
) {
}
