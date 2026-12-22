package com.shike.auth;

import com.shike.auth.dto.LoginRequest;
import com.shike.auth.dto.RegisterRequest;
import com.shike.auth.security.JwtService;
import com.shike.common.api.ErrorCode;
import com.shike.common.exception.ApiException;
import com.shike.user.AppUser;
import com.shike.user.AppUserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AppUserMapper appUserMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void loginRejectsWrongPassword() {
        AppUser user = new AppUser();
        user.setId(1L);
        user.setUsername("demo");
        user.setPasswordHash("hash");
        user.setStatus(1);

        when(appUserMapper.selectOne(any())).thenReturn(user);
        when(passwordEncoder.matches("wrong-password", "hash")).thenReturn(false);

        ApiException exception = assertThrows(
                ApiException.class,
                () -> authService.login(new LoginRequest("demo", "wrong-password"))
        );

        assertEquals(ErrorCode.UNAUTHORIZED, exception.getErrorCode());
    }

    @Test
    void registerRejectsDuplicateUsername() {
        when(appUserMapper.selectCount(any())).thenReturn(1L);

        ApiException exception = assertThrows(
                ApiException.class,
                () -> authService.register(new RegisterRequest("demo", "password123", null))
        );

        assertEquals(ErrorCode.CONFLICT, exception.getErrorCode());
    }

    @Test
    void registerMapsDuplicateKeyToConflict() {
        when(appUserMapper.selectCount(any())).thenReturn(0L);
        when(passwordEncoder.encode("password123")).thenReturn("hash");
        when(appUserMapper.insert(any(AppUser.class)))
                .thenThrow(new DuplicateKeyException("duplicate username"));

        ApiException exception = assertThrows(
                ApiException.class,
                () -> authService.register(new RegisterRequest("demo", "password123", null))
        );

        assertEquals(ErrorCode.CONFLICT, exception.getErrorCode());
    }
}
