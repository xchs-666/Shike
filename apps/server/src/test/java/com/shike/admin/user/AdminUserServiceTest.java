package com.shike.admin.user;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shike.admin.dto.AdminUserItem;
import com.shike.admin.dto.AdminUserPageData;
import com.shike.admin.dto.AdminUserRow;
import com.shike.admin.dto.OnlineUserData;
import com.shike.admin.dto.OnlineUserItem;
import com.shike.admin.dto.UserIdResult;
import com.shike.common.api.ErrorCode;
import com.shike.common.exception.ApiException;
import com.shike.profile.UserProfileMapper;
import com.shike.user.AppUser;
import com.shike.user.AppUserMapper;
import com.shike.user.OnlinePresenceService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {

    @Mock
    private AdminUserMapper adminUserMapper;

    @Mock
    private AppUserMapper appUserMapper;

    @Mock
    private UserProfileMapper userProfileMapper;

    @Mock
    private OnlinePresenceService onlinePresenceService;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AdminUserService service;

    @BeforeAll
    static void initLambdaCache() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                AppUser.class
        );
    }

    @BeforeEach
    void setUp() {
        service = new AdminUserService(
                adminUserMapper,
                appUserMapper,
                userProfileMapper,
                onlinePresenceService,
                passwordEncoder
        );
    }

    @Test
    void pageListMergesOnlineStatusAndMapsContractFields() {
        AdminUserRow onlineRow = new AdminUserRow();
        onlineRow.setId(1L);
        onlineRow.setUsername("demo");
        onlineRow.setNickname("演示用户");
        onlineRow.setRole("USER");
        onlineRow.setStatus(1);
        onlineRow.setGender(1);
        onlineRow.setGoalType(2);
        onlineRow.setBirthDate(LocalDate.of(2004, 1, 1));
        onlineRow.setRecordCount(12L);
        onlineRow.setFeedbackCount(1L);
        onlineRow.setLastLoginAt(LocalDateTime.of(2026, 12, 25, 10, 0));
        onlineRow.setCreatedAt(LocalDateTime.of(2026, 12, 1, 9, 0));

        AdminUserRow offlineRow = new AdminUserRow();
        offlineRow.setId(2L);
        offlineRow.setUsername("offline");
        offlineRow.setNickname("离线用户");
        offlineRow.setRole("USER");
        offlineRow.setStatus(1);
        offlineRow.setGender(0);
        offlineRow.setGoalType(1);

        Page<AdminUserRow> page = new Page<>(1, 20);
        page.setRecords(List.of(onlineRow, offlineRow));
        page.setTotal(2);
        when(adminUserMapper.selectAdminUserPage(any(), any(), any(), any())).thenReturn(page);
        when(onlinePresenceService.onlineUsers()).thenReturn(List.of(
                new OnlinePresenceService.OnlineUser(1L, Instant.parse("2026-12-25T08:20:11Z"))
        ));

        AdminUserPageData data = service.list(1, 20, null, null, null);

        assertEquals(2, data.items().size());
        assertEquals(2, data.total());
        assertEquals(1, data.page());
        assertEquals(20, data.size());

        AdminUserItem online = data.items().get(0);
        assertEquals(1L, online.id());
        assertEquals("demo", online.username());
        assertEquals("演示用户", online.nickname());
        assertEquals("USER", online.role());
        assertEquals(1, online.status());
        assertEquals(1, online.gender());
        assertEquals(2, online.goalType());
        assertEquals(LocalDate.of(2004, 1, 1), online.birthDate());
        assertEquals(12L, online.recordCount());
        assertEquals(1L, online.feedbackCount());
        assertTrue(online.online());
        assertEquals("2026-12-25T16:20:11+08:00", online.lastSeen().toString());
        assertEquals("2026-12-25T18:00+08:00", online.lastLoginAt().toString());
        assertEquals("2026-12-01T17:00+08:00", online.createdAt().toString());

        AdminUserItem offline = data.items().get(1);
        assertFalse(offline.online());
        assertNull(offline.lastSeen());
        assertEquals(0L, offline.recordCount());
        assertEquals(0L, offline.feedbackCount());
    }

    @Test
    void onlineListSkipsDeletedUsersAndKeepsPresenceOrder() {
        when(onlinePresenceService.onlineUsers()).thenReturn(List.of(
                new OnlinePresenceService.OnlineUser(1L, Instant.parse("2026-12-25T08:20:11Z")),
                new OnlinePresenceService.OnlineUser(2L, Instant.parse("2026-12-25T08:21:11Z"))
        ));
        AppUser survivor = new AppUser();
        survivor.setId(2L);
        survivor.setUsername("demo2");
        survivor.setNickname("演示2");
        survivor.setAvatarUrl("https://example.com/a.png");
        survivor.setRole("ADMIN");
        when(appUserMapper.selectByIds(any())).thenReturn(List.of(survivor));

        OnlineUserData data = service.online();

        assertEquals(1, data.total());
        assertEquals(1, data.items().size());
        OnlineUserItem item = data.items().get(0);
        assertEquals(2L, item.userId());
        assertEquals("demo2", item.username());
        assertEquals("演示2", item.nickname());
        assertEquals("ADMIN", item.role());
        assertEquals("2026-12-25T16:21:11+08:00", item.lastSeen().toString());
    }

    @Test
    void disablingSelfIsRejected() {
        ApiException exception = assertThrows(
                ApiException.class,
                () -> service.updateStatus(5L, 5L, 0)
        );

        assertEquals(ErrorCode.FORBIDDEN, exception.getErrorCode());
        verifyNoInteractions(appUserMapper, adminUserMapper);
    }

    @Test
    void disablingLastActiveAdminIsRejected() {
        AppUser admin = adminUser(2L);
        when(appUserMapper.selectById(2L)).thenReturn(admin);
        when(appUserMapper.selectCount(any())).thenReturn(1L);

        ApiException exception = assertThrows(
                ApiException.class,
                () -> service.updateStatus(1L, 2L, 0)
        );

        assertEquals(ErrorCode.FORBIDDEN, exception.getErrorCode());
        verify(appUserMapper, never()).update(any(), any());
    }

    @Test
    void demotingLastActiveAdminIsRejected() {
        AppUser admin = adminUser(2L);
        when(appUserMapper.selectById(2L)).thenReturn(admin);
        when(appUserMapper.selectCount(any())).thenReturn(1L);

        ApiException exception = assertThrows(
                ApiException.class,
                () -> service.updateRole(1L, 2L, "USER")
        );

        assertEquals(ErrorCode.FORBIDDEN, exception.getErrorCode());
        verify(appUserMapper, never()).update(any(), any());
    }

    @Test
    void demotingSelfIsRejected() {
        ApiException exception = assertThrows(
                ApiException.class,
                () -> service.updateRole(5L, 5L, "USER")
        );

        assertEquals(ErrorCode.FORBIDDEN, exception.getErrorCode());
        verifyNoInteractions(appUserMapper, adminUserMapper);
    }

    @Test
    void resetPasswordEncodesWithBcryptAndUpdatesOnlyHash() {
        AppUser user = new AppUser();
        user.setId(3L);
        user.setRole("USER");
        user.setStatus(1);
        when(appUserMapper.selectById(3L)).thenReturn(user);
        when(passwordEncoder.encode("NewPass#2026")).thenReturn("$2a$10$encoded");

        UserIdResult result = service.resetPassword(3L, "NewPass#2026");

        assertEquals(3L, result.id());
        verify(passwordEncoder).encode("NewPass#2026");
        ArgumentCaptor<LambdaUpdateWrapper<AppUser>> wrapperCaptor =
                ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(appUserMapper).update(isNull(), wrapperCaptor.capture());
        LambdaUpdateWrapper<AppUser> updateWrapper = wrapperCaptor.getValue();
        assertTrue(updateWrapper.getSqlSet().contains("password_hash"));
        assertTrue(updateWrapper.getParamNameValuePairs().containsValue("$2a$10$encoded"));
    }

    @Test
    void resetPasswordRejectsInvalidLength() {
        ApiException exception = assertThrows(
                ApiException.class,
                () -> service.resetPassword(3L, "short")
        );

        assertEquals(ErrorCode.VALIDATION_ERROR, exception.getErrorCode());
        verifyNoInteractions(passwordEncoder, appUserMapper);
    }

    @Test
    void updateStatusRejectsInvalidValue() {
        ApiException exception = assertThrows(
                ApiException.class,
                () -> service.updateStatus(1L, 2L, 2)
        );

        assertEquals(ErrorCode.VALIDATION_ERROR, exception.getErrorCode());
        verifyNoInteractions(appUserMapper);
    }

    private static AppUser adminUser(Long id) {
        AppUser admin = new AppUser();
        admin.setId(id);
        admin.setRole("ADMIN");
        admin.setStatus(1);
        return admin;
    }
}
