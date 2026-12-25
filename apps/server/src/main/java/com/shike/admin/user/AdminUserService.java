package com.shike.admin.user;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shike.admin.dto.AdminUserDetail;
import com.shike.admin.dto.AdminUserItem;
import com.shike.admin.dto.AdminUserPageData;
import com.shike.admin.dto.AdminUserRow;
import com.shike.admin.dto.OnlineUserData;
import com.shike.admin.dto.OnlineUserItem;
import com.shike.admin.dto.UserIdResult;
import com.shike.admin.dto.UserRoleResult;
import com.shike.admin.dto.UserStatusResult;
import com.shike.common.api.ErrorCode;
import com.shike.common.exception.ApiException;
import com.shike.profile.UserProfile;
import com.shike.profile.UserProfileMapper;
import com.shike.user.AppUser;
import com.shike.user.AppUserMapper;
import com.shike.user.OnlinePresenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminUserService {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Shanghai");

    private final AdminUserMapper adminUserMapper;
    private final AppUserMapper appUserMapper;
    private final UserProfileMapper userProfileMapper;
    private final OnlinePresenceService onlinePresenceService;
    private final PasswordEncoder passwordEncoder;

    public AdminUserPageData list(int page, int size, String keyword, Integer status, String role) {
        if (status != null && status != 1 && status != 0) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "status 只能为 0 或 1");
        }
        String normalizedRole = normalizeRoleFilter(role);
        Page<AdminUserRow> pageRequest = new Page<>(page, size);
        IPage<AdminUserRow> result =
                adminUserMapper.selectAdminUserPage(pageRequest, keyword, status, normalizedRole);
        Map<Long, Instant> online = onlineMap();
        List<AdminUserItem> items = result.getRecords().stream()
                .map(row -> toItem(row, online))
                .toList();
        return new AdminUserPageData(items, result.getTotal(), page, size);
    }

    public OnlineUserData online() {
        List<OnlinePresenceService.OnlineUser> onlineUsers = onlinePresenceService.onlineUsers();
        if (onlineUsers.isEmpty()) {
            return new OnlineUserData(List.of(), 0);
        }
        List<Long> userIds = onlineUsers.stream().map(OnlinePresenceService.OnlineUser::userId).toList();
        Map<Long, AppUser> usersById = appUserMapper.selectByIds(userIds).stream()
                .collect(Collectors.toMap(AppUser::getId, Function.identity()));
        List<OnlineUserItem> items = onlineUsers.stream()
                .filter(onlineUser -> usersById.containsKey(onlineUser.userId()))
                .map(onlineUser -> toOnlineItem(usersById.get(onlineUser.userId()), onlineUser.lastSeen()))
                .toList();
        return new OnlineUserData(items, items.size());
    }

    public AdminUserDetail detail(Long id) {
        AppUser user = requireUser(id);
        UserProfile profile = userProfileMapper.selectById(id);
        Instant lastSeen = onlineMap().get(id);
        return new AdminUserDetail(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getAvatarUrl(),
                defaultRole(user.getRole()),
                user.getStatus(),
                toOffset(user.getLastLoginAt()),
                toOffset(user.getLastActiveAt()),
                toOffset(user.getCreatedAt()),
                profile == null ? null : profile.getGender(),
                profile == null ? null : profile.getBirthDate(),
                profile == null ? null : profile.getHeightCm(),
                profile == null ? null : profile.getWeightKg(),
                profile == null ? null : profile.getActivityLevel(),
                profile == null ? null : profile.getGoalType(),
                value(adminUserMapper.countRecords(id)),
                value(adminUserMapper.countFeedback(id)),
                value(adminUserMapper.countConsult(id)),
                lastSeen != null,
                toOffsetInstant(lastSeen)
        );
    }

    @Transactional
    public UserStatusResult updateStatus(Long operatorId, Long id, Integer status) {
        if (status == null || (status != 1 && status != 0)) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "status 只能为 0 或 1");
        }
        if (status == 0 && id.equals(operatorId)) {
            throw new ApiException(ErrorCode.FORBIDDEN, "不能禁用自己");
        }
        AppUser target = requireUser(id);
        if (status == 0 && isLastActiveAdmin(target)) {
            throw new ApiException(ErrorCode.FORBIDDEN, "系统中至少需要保留一个正常状态的管理员");
        }
        appUserMapper.update(null, Wrappers.lambdaUpdate(AppUser.class)
                .eq(AppUser::getId, id)
                .set(AppUser::getStatus, status)
                .set(AppUser::getUpdatedAt, LocalDateTime.now(ZoneOffset.UTC)));
        return new UserStatusResult(id, status);
    }

    @Transactional
    public UserRoleResult updateRole(Long operatorId, Long id, String role) {
        String normalized = role == null ? "" : role.trim().toUpperCase();
        if (!"USER".equals(normalized) && !"ADMIN".equals(normalized)) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "role 只能为 USER 或 ADMIN");
        }
        if (id.equals(operatorId) && !"ADMIN".equals(normalized)) {
            throw new ApiException(ErrorCode.FORBIDDEN, "不能降级自己");
        }
        AppUser target = requireUser(id);
        if (!"ADMIN".equals(normalized) && isLastActiveAdmin(target)) {
            throw new ApiException(ErrorCode.FORBIDDEN, "系统中至少需要保留一个正常状态的管理员");
        }
        appUserMapper.update(null, Wrappers.lambdaUpdate(AppUser.class)
                .eq(AppUser::getId, id)
                .set(AppUser::getRole, normalized)
                .set(AppUser::getUpdatedAt, LocalDateTime.now(ZoneOffset.UTC)));
        return new UserRoleResult(id, normalized);
    }

    @Transactional
    public UserIdResult resetPassword(Long id, String password) {
        if (password == null || password.length() < 8 || password.length() > 64) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "密码长度需为 8-64 位");
        }
        requireUser(id);
        appUserMapper.update(null, Wrappers.lambdaUpdate(AppUser.class)
                .eq(AppUser::getId, id)
                .set(AppUser::getPasswordHash, passwordEncoder.encode(password))
                .set(AppUser::getUpdatedAt, LocalDateTime.now(ZoneOffset.UTC)));
        return new UserIdResult(id);
    }

    private AppUser requireUser(Long id) {
        AppUser user = appUserMapper.selectById(id);
        if (user == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        return user;
    }

    private boolean isLastActiveAdmin(AppUser target) {
        if (!"ADMIN".equals(target.getRole())) {
            return false;
        }
        if (!Integer.valueOf(1).equals(target.getStatus())) {
            return false;
        }
        Long activeAdminCount = appUserMapper.selectCount(Wrappers.lambdaQuery(AppUser.class)
                .eq(AppUser::getRole, "ADMIN")
                .eq(AppUser::getStatus, 1));
        return activeAdminCount == null || activeAdminCount <= 1;
    }

    private Map<Long, Instant> onlineMap() {
        return onlinePresenceService.onlineUsers().stream()
                .collect(Collectors.toMap(
                        OnlinePresenceService.OnlineUser::userId,
                        OnlinePresenceService.OnlineUser::lastSeen,
                        (left, right) -> left
                ));
    }

    private AdminUserItem toItem(AdminUserRow row, Map<Long, Instant> online) {
        Instant lastSeen = online.get(row.getId());
        return new AdminUserItem(
                row.getId(),
                row.getUsername(),
                row.getNickname(),
                row.getAvatarUrl(),
                defaultRole(row.getRole()),
                row.getStatus(),
                row.getGender(),
                row.getGoalType(),
                row.getBirthDate(),
                value(row.getRecordCount()),
                value(row.getFeedbackCount()),
                lastSeen != null,
                toOffsetInstant(lastSeen),
                toOffset(row.getLastLoginAt()),
                toOffset(row.getCreatedAt())
        );
    }

    private OnlineUserItem toOnlineItem(AppUser user, Instant lastSeen) {
        return new OnlineUserItem(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getAvatarUrl(),
                defaultRole(user.getRole()),
                toOffsetInstant(lastSeen)
        );
    }

    private static String normalizeRoleFilter(String role) {
        if (role == null || role.isBlank()) {
            return null;
        }
        String normalized = role.trim().toUpperCase();
        if (!"USER".equals(normalized) && !"ADMIN".equals(normalized)) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "role 只能为 USER 或 ADMIN");
        }
        return normalized;
    }

    private static String defaultRole(String role) {
        return role == null || role.isBlank() ? "USER" : role;
    }

    private static long value(Long number) {
        return number == null ? 0L : number;
    }

    private static OffsetDateTime toOffset(LocalDateTime utc) {
        if (utc == null) {
            return null;
        }
        return ZonedDateTime.of(utc, ZoneOffset.UTC)
                .withZoneSameInstant(APP_ZONE)
                .toOffsetDateTime();
    }

    private static OffsetDateTime toOffsetInstant(Instant instant) {
        return instant == null ? null : instant.atZone(APP_ZONE).toOffsetDateTime();
    }
}
