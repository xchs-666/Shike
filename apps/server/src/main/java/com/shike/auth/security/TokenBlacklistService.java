package com.shike.auth.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private static final String PREFIX = "auth:blacklist:";
    private final StringRedisTemplate redisTemplate;

    public boolean isBlacklisted(String jwtId) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(PREFIX + jwtId));
        } catch (DataAccessException exception) {
            // Redis 不可用时不阻断正常请求；黑名单只是退出登录的增强手段。
            log.warn("Redis 不可用，token 黑名单检查失败，暂按未拉黑处理: {}", exception.getMessage());
            return false;
        }
    }

    public void blacklist(String jwtId, Instant expiresAt) {
        Duration ttl = Duration.between(Instant.now(), expiresAt);
        if (ttl.isNegative() || ttl.isZero()) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(PREFIX + jwtId, "1", ttl);
        } catch (DataAccessException exception) {
            // 本地会话仍会被前端清理；这里记录失败，避免退出登录直接返回 500。
            log.error("Redis 不可用，token 黑名单写入失败，退出登录未在服务端生效", exception);
        }
    }
}
