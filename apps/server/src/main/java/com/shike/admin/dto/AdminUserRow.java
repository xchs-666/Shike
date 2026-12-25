package com.shike.admin.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 管理端用户分页 SQL 的原始行；时间字段保持 UTC LocalDateTime，由 Service 转 +08:00。
 */
@Data
public class AdminUserRow {

    private Long id;
    private String username;
    private String nickname;
    private String avatarUrl;
    private String role;
    private Integer status;
    private Integer gender;
    private Integer goalType;
    private LocalDate birthDate;
    private Long recordCount;
    private Long feedbackCount;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;
}
