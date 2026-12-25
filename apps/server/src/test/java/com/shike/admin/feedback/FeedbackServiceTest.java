package com.shike.admin.feedback;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shike.admin.dto.FeedbackCreateRequest;
import com.shike.admin.dto.FeedbackDetailData;
import com.shike.admin.dto.MyFeedbackItem;
import com.shike.common.api.ErrorCode;
import com.shike.common.exception.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeedbackServiceTest {

    private static final Long USER_ID = 7L;
    private static final Long ADMIN_ID = 2L;

    @Mock
    private UserFeedbackMapper mapper;

    private FeedbackService service;

    @BeforeEach
    void setUp() {
        service = new FeedbackService(mapper, new ObjectMapper());
    }

    @Test
    void submitInsertsPendingFeedbackWithSerializedImages() {
        when(mapper.insert(any(UserFeedback.class))).thenAnswer(invocation -> {
            UserFeedback feedback = invocation.getArgument(0);
            feedback.setId(42L);
            return 1;
        });

        MyFeedbackItem item = service.submit(USER_ID, new FeedbackCreateRequest(
                FeedbackCategory.BUG,
                "登录页在安卓机上错位",
                "13800000000",
                List.of("https://example.com/a.jpg")
        ));

        assertEquals(42L, item.id());
        assertEquals("PENDING", item.status());
        assertEquals("BUG", item.category());
        assertEquals(List.of("https://example.com/a.jpg"), item.images());
        assertNotNull(item.createdAt());

        ArgumentCaptor<UserFeedback> captor = ArgumentCaptor.forClass(UserFeedback.class);
        verify(mapper).insert(captor.capture());
        UserFeedback saved = captor.getValue();
        assertEquals(USER_ID, saved.getUserId());
        assertEquals("PENDING", saved.getStatus());
        assertEquals("BUG", saved.getCategory());
        assertTrue(saved.getImagesJson().contains("https://example.com/a.jpg"));
        assertNull(saved.getReply());
        assertNull(saved.getRepliedBy());
    }

    @Test
    void replyMarksResolvedAutomaticallyAndRecordsAdmin() {
        UserFeedback existing = new UserFeedback();
        existing.setId(5L);
        existing.setUserId(USER_ID);
        existing.setCategory("BUG");
        existing.setContent("登录页错位");
        existing.setStatus("PENDING");
        existing.setCreatedAt(LocalDateTime.of(2026, 12, 25, 4, 0));
        existing.setUpdatedAt(LocalDateTime.of(2026, 12, 25, 4, 0));
        when(mapper.selectById(5L)).thenReturn(existing);

        FeedbackRow row = new FeedbackRow();
        row.setId(5L);
        row.setUserId(USER_ID);
        row.setUsername("demo");
        row.setNickname("演示用户");
        row.setCategory("BUG");
        row.setContent("登录页错位");
        row.setStatus("RESOLVED");
        row.setReply("已记录，下个版本修复");
        row.setRepliedBy(ADMIN_ID);
        row.setRepliedByName("admin");
        row.setRepliedAt(LocalDateTime.of(2026, 12, 25, 5, 0));
        row.setCreatedAt(LocalDateTime.of(2026, 12, 25, 4, 0));
        row.setUpdatedAt(LocalDateTime.of(2026, 12, 25, 5, 0));
        when(mapper.selectFeedbackDetail(5L)).thenReturn(row);

        FeedbackDetailData detail = service.reply(5L, "已记录，下个版本修复", ADMIN_ID);

        assertEquals("RESOLVED", detail.status());
        assertEquals("已记录，下个版本修复", detail.reply());
        assertEquals("admin", detail.repliedByName());
        assertEquals("2026-12-25T13:00+08:00", detail.repliedAt().toString());

        ArgumentCaptor<UserFeedback> captor = ArgumentCaptor.forClass(UserFeedback.class);
        verify(mapper).updateById(captor.capture());
        UserFeedback saved = captor.getValue();
        assertEquals("RESOLVED", saved.getStatus());
        assertEquals(ADMIN_ID, saved.getRepliedBy());
        assertNotNull(saved.getRepliedAt());
        assertEquals("已记录，下个版本修复", saved.getReply());
    }

    @Test
    void invalidStatusFilterThrowsValidationError() {
        ApiException exception = assertThrows(ApiException.class,
                () -> service.adminList(1, 20, "BOGUS", null, null));

        assertEquals(ErrorCode.VALIDATION_ERROR, exception.getErrorCode());
        verify(mapper, never()).selectAdminPage(any(), any(), any(), any());
    }
}
