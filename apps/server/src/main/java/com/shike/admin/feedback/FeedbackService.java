package com.shike.admin.feedback;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shike.admin.dto.FeedbackCreateRequest;
import com.shike.admin.dto.FeedbackDetailData;
import com.shike.admin.dto.FeedbackItem;
import com.shike.admin.dto.FeedbackListData;
import com.shike.admin.dto.MyFeedbackItem;
import com.shike.admin.dto.MyFeedbackListData;
import com.shike.common.api.ErrorCode;
import com.shike.common.exception.ApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class FeedbackService {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Shanghai");

    private final UserFeedbackMapper userFeedbackMapper;
    private final ObjectMapper objectMapper;

    public MyFeedbackItem submit(Long userId, FeedbackCreateRequest request) {
        UserFeedback feedback = new UserFeedback();
        feedback.setUserId(userId);
        feedback.setCategory(request.category().name());
        feedback.setContent(request.content().trim());
        feedback.setContact(trimToNull(request.contact()));
        feedback.setImagesJson(toImagesJson(request.images()));
        feedback.setStatus(FeedbackStatus.PENDING.name());
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        feedback.setCreatedAt(now);
        feedback.setUpdatedAt(now);
        userFeedbackMapper.insert(feedback);
        return toMyItem(feedback);
    }

    public MyFeedbackListData myList(Long userId, int page, int size) {
        Page<UserFeedback> result = userFeedbackMapper.selectPage(
                new Page<>(page, size),
                Wrappers.lambdaQuery(UserFeedback.class)
                        .eq(UserFeedback::getUserId, userId)
                        .orderByDesc(UserFeedback::getCreatedAt)
                        .orderByDesc(UserFeedback::getId)
        );
        List<MyFeedbackItem> items = result.getRecords().stream()
                .map(this::toMyItem)
                .toList();
        return new MyFeedbackListData(items, result.getTotal(), page, size);
    }

    public FeedbackListData adminList(int page, int size, String status, String category, String keyword) {
        IPage<FeedbackRow> result = userFeedbackMapper.selectAdminPage(
                new Page<>(page, size),
                normalizeStatus(status),
                normalizeCategory(category),
                trimToNull(keyword)
        );
        List<FeedbackItem> items = result.getRecords().stream()
                .map(this::toItem)
                .toList();
        return new FeedbackListData(items, result.getTotal(), page, size);
    }

    public FeedbackDetailData detail(Long id) {
        return toDetail(requireRow(id));
    }

    public FeedbackDetailData reply(Long id, String reply, Long adminId) {
        String normalizedReply = reply == null ? "" : reply.trim();
        if (normalizedReply.isEmpty()) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "回复内容不能为空");
        }
        UserFeedback feedback = requireFeedback(id);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        feedback.setReply(normalizedReply);
        feedback.setRepliedBy(adminId);
        feedback.setRepliedAt(now);
        feedback.setStatus(FeedbackStatus.RESOLVED.name());
        feedback.setUpdatedAt(now);
        userFeedbackMapper.updateById(feedback);
        return toDetail(requireRow(id));
    }

    public FeedbackDetailData updateStatus(Long id, FeedbackStatus status) {
        UserFeedback feedback = requireFeedback(id);
        feedback.setStatus(status.name());
        feedback.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        userFeedbackMapper.updateById(feedback);
        return toDetail(requireRow(id));
    }

    private UserFeedback requireFeedback(Long id) {
        UserFeedback feedback = userFeedbackMapper.selectById(id);
        if (feedback == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "反馈不存在");
        }
        return feedback;
    }

    private FeedbackRow requireRow(Long id) {
        FeedbackRow row = userFeedbackMapper.selectFeedbackDetail(id);
        if (row == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "反馈不存在");
        }
        return row;
    }

    private String normalizeStatus(String status) {
        return normalizeEnum(FeedbackStatus.class, status, "状态");
    }

    private String normalizeCategory(String category) {
        return normalizeEnum(FeedbackCategory.class, category, "分类");
    }

    private <E extends Enum<E>> String normalizeEnum(Class<E> type, String value, String label) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(type, value.trim().toUpperCase()).name();
        } catch (IllegalArgumentException exception) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "无效的反馈" + label);
        }
    }

    private FeedbackItem toItem(FeedbackRow row) {
        return new FeedbackItem(
                row.getId(),
                row.getUserId(),
                row.getUsername(),
                row.getNickname(),
                row.getCategory(),
                row.getContent(),
                row.getContact(),
                parseImages(row.getImagesJson()),
                row.getStatus(),
                row.getReply(),
                row.getRepliedByName(),
                toOffsetDateTime(row.getCreatedAt()),
                toOffsetDateTime(row.getRepliedAt())
        );
    }

    private FeedbackDetailData toDetail(FeedbackRow row) {
        return new FeedbackDetailData(
                row.getId(),
                row.getUserId(),
                row.getUsername(),
                row.getNickname(),
                row.getCategory(),
                row.getContent(),
                row.getContact(),
                parseImages(row.getImagesJson()),
                row.getStatus(),
                row.getReply(),
                row.getRepliedByName(),
                toOffsetDateTime(row.getCreatedAt()),
                toOffsetDateTime(row.getRepliedAt()),
                toOffsetDateTime(row.getUpdatedAt())
        );
    }

    private MyFeedbackItem toMyItem(UserFeedback feedback) {
        return new MyFeedbackItem(
                feedback.getId(),
                feedback.getCategory(),
                feedback.getContent(),
                feedback.getContact(),
                parseImages(feedback.getImagesJson()),
                feedback.getStatus(),
                feedback.getReply(),
                toOffsetDateTime(feedback.getCreatedAt()),
                toOffsetDateTime(feedback.getRepliedAt())
        );
    }

    private String toImagesJson(List<String> images) {
        if (images == null || images.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(images);
        } catch (JsonProcessingException exception) {
            log.error("Failed to serialize feedback images", exception);
            throw new ApiException(ErrorCode.INTERNAL_ERROR, "图片信息处理失败");
        }
    }

    private List<String> parseImages(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {
            });
        } catch (JsonProcessingException exception) {
            log.warn("Failed to parse feedback images_json: {}", exception.getMessage());
            return List.of();
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private OffsetDateTime toOffsetDateTime(LocalDateTime value) {
        if (value == null) {
            return null;
        }
        return ZonedDateTime.of(value, ZoneOffset.UTC)
                .withZoneSameInstant(APP_ZONE)
                .toOffsetDateTime();
    }
}
