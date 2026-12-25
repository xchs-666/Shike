-- 管理后台与开放能力基础（2026-12-25）
-- 1. 用户角色与活跃时间
-- 2. 管理操作日志
-- 3. 用户反馈
-- 4. 更新日志
-- 5. 系统/网络配置（密钥密文存储）

ALTER TABLE app_user
    ADD COLUMN role VARCHAR(16) NOT NULL DEFAULT 'USER' COMMENT 'USER=普通用户, ADMIN=管理员' AFTER status,
    ADD COLUMN last_active_at DATETIME(3) NULL COMMENT '最近活跃时间（登录或在线心跳）' AFTER last_login_at,
    ADD CONSTRAINT chk_app_user_role CHECK (role IN ('USER', 'ADMIN'));

-- ------------------------------------------------------------
-- 管理操作日志
-- ------------------------------------------------------------
CREATE TABLE operation_log (
    id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    operator_id    BIGINT UNSIGNED NULL COMMENT '操作者用户 ID，系统操作为空',
    operator_name  VARCHAR(64)     NULL COMMENT '操作者用户名',
    module         VARCHAR(64)     NOT NULL COMMENT '模块，例如 用户管理',
    action         VARCHAR(128)    NOT NULL COMMENT '动作，例如 封禁用户',
    method         VARCHAR(16)     NULL,
    path           VARCHAR(255)    NULL,
    ip             VARCHAR(64)     NULL,
    user_agent     VARCHAR(512)    NULL,
    params         TEXT            NULL COMMENT '脱敏后的请求参数',
    status         VARCHAR(16)     NOT NULL DEFAULT 'SUCCESS' COMMENT 'SUCCESS / FAILED',
    error_message  VARCHAR(500)    NULL,
    cost_ms        INT             NULL,
    created_at     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_operation_log_time (created_at),
    KEY idx_operation_log_operator (operator_id, created_at),
    CONSTRAINT chk_operation_log_status CHECK (status IN ('SUCCESS', 'FAILED'))
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci
  COMMENT='管理操作日志';

-- ------------------------------------------------------------
-- 用户反馈
-- ------------------------------------------------------------
CREATE TABLE user_feedback (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id     BIGINT UNSIGNED NOT NULL,
    category    VARCHAR(32)     NOT NULL DEFAULT 'OTHER' COMMENT 'BUG / FEATURE / CONTENT / ACCOUNT / OTHER',
    content     TEXT            NOT NULL,
    contact     VARCHAR(128)    NULL,
    images_json JSON            NULL COMMENT '图片地址数组',
    status      VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING / PROCESSING / RESOLVED / CLOSED',
    reply       TEXT            NULL COMMENT '管理员回复',
    replied_by  BIGINT UNSIGNED NULL,
    replied_at  DATETIME(3)     NULL,
    created_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_feedback_status_time (status, created_at),
    KEY idx_feedback_user (user_id, created_at),
    CONSTRAINT fk_feedback_user
        FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE CASCADE,
    CONSTRAINT chk_feedback_status CHECK (status IN ('PENDING', 'PROCESSING', 'RESOLVED', 'CLOSED'))
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci
  COMMENT='用户反馈';

-- ------------------------------------------------------------
-- 更新日志（App 端可拉取发布版本）
-- ------------------------------------------------------------
CREATE TABLE changelog (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    version     VARCHAR(32)     NOT NULL COMMENT '例如 v0.1.1',
    title       VARCHAR(128)    NOT NULL,
    content     TEXT            NOT NULL,
    tags        VARCHAR(255)    NULL COMMENT '逗号分隔标签',
    published   TINYINT         NOT NULL DEFAULT 1 COMMENT '1=已发布, 0=草稿',
    created_by  BIGINT UNSIGNED NULL,
    created_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_changelog_version (version),
    KEY idx_changelog_published (published, created_at)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci
  COMMENT='更新日志';

-- ------------------------------------------------------------
-- 系统 / 网络配置
-- ------------------------------------------------------------
CREATE TABLE system_config (
    config_key   VARCHAR(64)  NOT NULL,
    config_value TEXT         NULL,
    category     VARCHAR(32)  NOT NULL DEFAULT 'SYSTEM',
    description  VARCHAR(255) NULL,
    is_secret    TINYINT      NOT NULL DEFAULT 0 COMMENT '1=密文存储，接口只回显掩码',
    updated_by   BIGINT UNSIGNED NULL,
    updated_at   DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                 ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (config_key)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci
  COMMENT='系统与网络配置';
