package com.shike.admin.feedback;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理端反馈列表/详情查询行：user_feedback 与 app_user（提交用户、回复管理员）联表结果。
 */
@Data
public class FeedbackRow {

    private Long id;
    private Long userId;
    private String username;
    private String nickname;
    private String category;
    private String content;
    private String contact;
    private String imagesJson;
    private String status;
    private String reply;
    private Long repliedBy;
    private String repliedByName;
    private LocalDateTime repliedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
