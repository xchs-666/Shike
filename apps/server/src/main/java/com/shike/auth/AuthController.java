package com.shike.auth;

import com.shike.auth.dto.AuthData;
import com.shike.auth.dto.LoginRequest;
import com.shike.auth.dto.RegisterRequest;
import com.shike.auth.dto.UserResponse;
import com.shike.auth.security.AuthPrincipal;
import com.shike.auth.security.JwtService;
import com.shike.auth.security.TokenBlacklistService;
import com.shike.common.api.ApiResponse;
import io.jsonwebtoken.JwtException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final TokenBlacklistService tokenBlacklistService;

    @PostMapping("/register")
    public ApiResponse<AuthData> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok(authService.register(request));
    }

    @PostMapping("/login")
    public ApiResponse<AuthData> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization
    ) {
        if (authorization != null && authorization.startsWith("Bearer ")) {
            try {
                JwtService.JwtPayload payload = jwtService.parse(authorization.substring(7));
                tokenBlacklistService.blacklist(payload.jwtId(), payload.expiresAt());
            } catch (JwtException | IllegalArgumentException ignored) {
                // A valid authenticated request reaches here; invalid tokens are handled by the filter.
            }
        }
        return ApiResponse.ok(null);
    }

    @GetMapping("/me")
    public ApiResponse<UserResponse> me(@AuthenticationPrincipal AuthPrincipal principal) {
        return ApiResponse.ok(authService.me(principal.userId()));
    }
}
