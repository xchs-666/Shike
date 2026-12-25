package com.shike.auth;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.shike.auth.dto.AuthData;
import com.shike.auth.dto.LoginRequest;
import com.shike.auth.dto.RegisterRequest;
import com.shike.auth.dto.UserResponse;
import com.shike.auth.security.JwtService;
import com.shike.common.api.ErrorCode;
import com.shike.common.exception.ApiException;
import com.shike.user.AppUser;
import com.shike.user.AppUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Shanghai");

    private final AppUserMapper appUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthData register(RegisterRequest request) {
        String username = request.username().trim();
        Long count = appUserMapper.selectCount(
                Wrappers.lambdaQuery(AppUser.class).eq(AppUser::getUsername, username)
        );
        if (count != null && count > 0) {
            throw new ApiException(ErrorCode.CONFLICT, "用户名已存在");
        }

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setNickname(
                request.nickname() == null || request.nickname().isBlank()
                        ? username
                        : request.nickname().trim()
        );
        user.setStatus(1);
        user.setRole("USER");
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        try {
            appUserMapper.insert(user);
        } catch (DuplicateKeyException exception) {
            // 并发注册时前面的 selectCount 可能都通过，最终由数据库唯一索引兜底。
            throw new ApiException(ErrorCode.CONFLICT, "用户名已存在");
        }
        return issue(user);
    }

    @Transactional
    public AuthData login(LoginRequest request) {
        AppUser user = appUserMapper.selectOne(
                Wrappers.lambdaQuery(AppUser.class).eq(AppUser::getUsername, request.username().trim())
        );
        if (user == null
                || user.getStatus() == null
                || user.getStatus() == 0
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(ErrorCode.UNAUTHORIZED, "用户名或密码错误");
        }

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        user.setLastLoginAt(now);
        user.setLastActiveAt(now);
        user.setUpdatedAt(now);
        appUserMapper.updateById(user);
        return issue(user);
    }

    public UserResponse me(Long userId) {
        AppUser user = appUserMapper.selectById(userId);
        if (user == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        return toUserResponse(user);
    }

    private AuthData issue(AppUser user) {
        String role = user.getRole() == null ? "USER" : user.getRole();
        JwtService.IssuedToken issuedToken = jwtService.issue(user.getId(), user.getUsername(), role);
        return new AuthData(
                issuedToken.token(),
                issuedToken.expiresAt().atZone(APP_ZONE).toOffsetDateTime(),
                toUserResponse(user)
        );
    }

    private UserResponse toUserResponse(AppUser user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getAvatarUrl(),
                user.getRole() == null ? "USER" : user.getRole(),
                user.getCreatedAt() == null
                        ? null
                        : ZonedDateTime.of(user.getCreatedAt(), ZoneOffset.UTC)
                                .withZoneSameInstant(APP_ZONE)
                                .toOffsetDateTime()
        );
    }
}
