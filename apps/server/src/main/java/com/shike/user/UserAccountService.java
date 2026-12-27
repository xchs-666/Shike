package com.shike.user;

import com.shike.auth.dto.UserResponse;
import com.shike.common.api.ErrorCode;
import com.shike.common.exception.ApiException;
import com.shike.config.UploadProperties;
import com.shike.user.dto.UserUpdateRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserAccountService {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Shanghai");

    private final AppUserMapper appUserMapper;
    private final UploadProperties uploadProperties;

    public UserResponse updateNickname(Long userId, UserUpdateRequest request) {
        AppUser user = requireUser(userId);
        String nickname = request.nickname().trim();
        if (nickname.isEmpty()) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "昵称不能为空");
        }
        if (nickname.length() > 32) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "昵称最多 32 个字符");
        }
        user.setNickname(nickname);
        user.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        appUserMapper.updateById(user);
        return toUserResponse(user);
    }

    public UserResponse updateAvatar(Long userId, MultipartFile file) {
        AppUser user = requireUser(userId);
        if (file == null || file.isEmpty()) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "请选择头像图片");
        }
        if (file.getSize() > uploadProperties.getAvatarMaxBytes()) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "头像图片不能超过 5 MB");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException exception) {
            throw new ApiException(ErrorCode.INTERNAL_ERROR, "头像读取失败，请重试");
        }
        String extension = imageExtension(bytes);
        if (extension == null) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "头像仅支持 JPEG / PNG / WebP 图片");
        }

        Path avatarDir = Paths.get(uploadProperties.getDir())
                .toAbsolutePath()
                .normalize()
                .resolve("avatars");
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        try {
            Files.createDirectories(avatarDir);
            Files.write(avatarDir.resolve(fileName), bytes);
        } catch (IOException exception) {
            log.error("Failed to save avatar", exception);
            throw new ApiException(ErrorCode.INTERNAL_ERROR, "头像保存失败，请稍后重试");
        }

        String baseUrl = uploadProperties.getPublicBaseUrl() == null
                ? ""
                : uploadProperties.getPublicBaseUrl().trim().replaceAll("/+$", "");
        String oldAvatarUrl = user.getAvatarUrl();
        String avatarUrl = baseUrl + "/uploads/avatars/" + fileName;

        user.setAvatarUrl(avatarUrl);
        user.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        appUserMapper.updateById(user);
        deleteOldLocalAvatar(oldAvatarUrl, avatarDir, baseUrl);
        return toUserResponse(user);
    }

    private AppUser requireUser(Long userId) {
        AppUser user = appUserMapper.selectById(userId);
        if (user == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        return user;
    }

    private void deleteOldLocalAvatar(String oldAvatarUrl, Path avatarDir, String baseUrl) {
        if (oldAvatarUrl == null) {
            return;
        }
        String prefix = baseUrl + "/uploads/avatars/";
        if (!oldAvatarUrl.startsWith(prefix)) {
            return;
        }
        String oldFileName = oldAvatarUrl.substring(prefix.length());
        if (oldFileName.isEmpty() || oldFileName.contains("/") || oldFileName.contains("\\")) {
            return;
        }
        try {
            Files.deleteIfExists(avatarDir.resolve(oldFileName));
        } catch (IOException exception) {
            log.warn("Failed to delete old avatar file: {}", exception.getMessage());
        }
    }

    private String imageExtension(byte[] bytes) {
        if (bytes == null || bytes.length < 12) {
            return null;
        }
        if ((bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if ((bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G') {
            return "png";
        }
        if (bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "webp";
        }
        return null;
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
