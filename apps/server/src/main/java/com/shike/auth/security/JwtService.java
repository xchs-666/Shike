package com.shike.auth.security;

import com.shike.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    private final SecretKey key;
    private final Duration expiration;

    public JwtService(JwtProperties properties) {
        String secret = properties.getSecret();
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("app.jwt.secret must be at least 32 bytes");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiration = properties.getExpiration();
    }

    public IssuedToken issue(Long userId, String username, String role) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(expiration);
        String token = Jwts.builder()
                .subject(username)
                .claim("uid", userId)
                .claim("role", role == null ? "USER" : role)
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(key)
                .compact();
        return new IssuedToken(token, expiresAt);
    }

    public JwtPayload parse(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        Object uidValue = claims.get("uid");
        if (!(uidValue instanceof Number number)) {
            throw new JwtException("missing uid claim");
        }
        if (claims.getId() == null || claims.getSubject() == null || claims.getExpiration() == null) {
            throw new JwtException("missing token claims");
        }
        String role = claims.get("role", String.class);
        if (role == null || role.isBlank()) {
            role = "USER";
        }
        return new JwtPayload(
                number.longValue(),
                claims.getSubject(),
                role,
                claims.getId(),
                claims.getExpiration().toInstant()
        );
    }

    public record IssuedToken(String token, Instant expiresAt) {
    }

    public record JwtPayload(Long userId, String username, String role, String jwtId, Instant expiresAt) {
    }
}
