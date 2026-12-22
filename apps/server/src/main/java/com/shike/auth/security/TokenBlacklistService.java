package com.shike.auth.security;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private static final String PREFIX = "auth:blacklist:";
    private final StringRedisTemplate redisTemplate;

    public boolean isBlacklisted(String jwtId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(PREFIX + jwtId));
    }

    public void blacklist(String jwtId, Instant expiresAt) {
        Duration ttl = Duration.between(Instant.now(), expiresAt);
        if (ttl.isNegative() || ttl.isZero()) {
            return;
        }
        redisTemplate.opsForValue().set(PREFIX + jwtId, "1", ttl);
    }
}
