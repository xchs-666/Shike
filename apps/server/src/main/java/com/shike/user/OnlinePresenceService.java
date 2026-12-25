package com.shike.user;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * 用户在线状态。登录后的每个请求都会刷新 Redis 心跳（TTL 5 分钟），
 * 管理后台按用户 ID 查询心跳，实现“准实时”的在线状态。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OnlinePresenceService {

    private static final String KEY_PREFIX = "presence:user:";
    private static final Duration TTL = Duration.ofMinutes(5);

    private final StringRedisTemplate redisTemplate;

    public void touch(Long userId) {
        if (userId == null) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(KEY_PREFIX + userId, Instant.now().toString(), TTL);
        } catch (DataAccessException exception) {
            log.debug("Presence heartbeat failed for user {}: {}", userId, exception.getMessage());
        }
    }

    public List<OnlineUser> onlineUsers() {
        List<String> keys = scanKeys();
        if (keys.isEmpty()) {
            return List.of();
        }
        List<String> values = redisTemplate.opsForValue().multiGet(keys);
        List<OnlineUser> result = new ArrayList<>();
        for (int i = 0; i < keys.size(); i++) {
            String key = keys.get(i);
            Long userId = parseUserId(key);
            Instant lastSeen = parseInstant(values == null ? null : values.get(i));
            if (userId != null && lastSeen != null) {
                result.add(new OnlineUser(userId, lastSeen));
            }
        }
        result.sort((left, right) -> right.lastSeen().compareTo(left.lastSeen()));
        return result;
    }

    private List<String> scanKeys() {
        List<String> keys = new ArrayList<>();
        try (Cursor<String> cursor = redisTemplate.scan(
                ScanOptions.scanOptions().match(KEY_PREFIX + "*").count(1000).build()
        )) {
            cursor.forEachRemaining(keys::add);
        } catch (DataAccessException exception) {
            log.warn("Failed to scan online users: {}", exception.getMessage());
        }
        return keys;
    }

    private Long parseUserId(String key) {
        if (key == null || !key.startsWith(KEY_PREFIX)) {
            return null;
        }
        try {
            return Long.parseLong(key.substring(KEY_PREFIX.length()));
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private Instant parseInstant(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException exception) {
            return null;
        }
    }

    public record OnlineUser(Long userId, Instant lastSeen) {
    }
}
