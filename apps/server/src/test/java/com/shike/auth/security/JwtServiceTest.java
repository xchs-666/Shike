package com.shike.auth.security;

import com.shike.config.JwtProperties;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    @Test
    void issuesAndParsesToken() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("01234567890123456789012345678901");
        properties.setExpiration(Duration.ofHours(1));

        JwtService jwtService = new JwtService(properties);
        JwtService.IssuedToken issuedToken = jwtService.issue(9L, "demo", "ADMIN");

        JwtService.JwtPayload payload = jwtService.parse(issuedToken.token());

        assertEquals(9L, payload.userId());
        assertEquals("demo", payload.username());
        assertEquals("ADMIN", payload.role());
        assertNotNull(payload.jwtId());
        assertTrue(payload.expiresAt().isAfter(Instant.now()));
    }

    @Test
    void rejectsMalformedToken() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("01234567890123456789012345678901");
        properties.setExpiration(Duration.ofHours(1));

        JwtService jwtService = new JwtService(properties);

        assertThrows(JwtException.class, () -> jwtService.parse("not-a-jwt"));
    }
}
