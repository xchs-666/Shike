package com.shike.user;

import com.shike.auth.dto.UserResponse;
import com.shike.common.api.ErrorCode;
import com.shike.common.exception.ApiException;
import com.shike.config.UploadProperties;
import com.shike.user.dto.UserUpdateRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserAccountServiceTest {

    @Mock
    private AppUserMapper appUserMapper;

    @TempDir
    private Path tempDir;

    private UserAccountService service;
    private AppUser user;

    @BeforeEach
    void setUp() {
        UploadProperties properties = new UploadProperties();
        properties.setDir(tempDir.toString());
        properties.setPublicBaseUrl("https://api.example.com/");
        service = new UserAccountService(appUserMapper, properties);
        user = new AppUser();
        user.setId(1L);
        user.setUsername("demo");
        user.setNickname("演示用户");
        user.setStatus(1);
        user.setRole("USER");
        user.setCreatedAt(LocalDateTime.of(2026, 1, 1, 0, 0));
    }

    @Test
    void updatesNicknameAndReturnsUserResponse() {
        when(appUserMapper.selectById(1L)).thenReturn(user);

        UserResponse response = service.updateNickname(1L, new UserUpdateRequest("  新的昵称  "));

        assertEquals("新的昵称", response.nickname());
        assertEquals("USER", response.role());
        verify(appUserMapper).updateById(user);
    }

    @Test
    void uploadsValidAvatarAndStoresPublicUrl() throws Exception {
        when(appUserMapper.selectById(1L)).thenReturn(user);
        byte[] png = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
        MockMultipartFile file = new MockMultipartFile("avatar", "avatar.png", "image/png", png);

        UserResponse response = service.updateAvatar(1L, file);

        assertNotNull(response.avatarUrl());
        assertTrue(response.avatarUrl().startsWith("https://api.example.com/uploads/avatars/"));
        assertTrue(response.avatarUrl().endsWith(".png"));
        String fileName = response.avatarUrl().substring("https://api.example.com/uploads/avatars/".length());
        assertTrue(Files.exists(tempDir.resolve("avatars").resolve(fileName)));
        verify(appUserMapper).updateById(user);
    }

    @Test
    void rejectsUnsupportedAvatarFormat() {
        when(appUserMapper.selectById(1L)).thenReturn(user);
        MockMultipartFile file = new MockMultipartFile("avatar", "a.txt", "text/plain", "not an image".getBytes());

        ApiException exception = assertThrows(ApiException.class, () -> service.updateAvatar(1L, file));

        assertEquals(ErrorCode.VALIDATION_ERROR, exception.getErrorCode());
    }
}
