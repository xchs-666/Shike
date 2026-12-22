-- ============================================================
-- 「食刻」v0.1 数据库结构（MySQL 8.0）
-- 说明：
--   1. 本文件是设计稿/初始化参考；正式实现使用 Flyway 管理迁移。
--   2. 应用连接统一使用 UTC；业务日期按 Asia/Shanghai 计算。
--   3. 不保存用户原始图片；仅保存图片 SHA-256。
-- ============================================================

CREATE DATABASE IF NOT EXISTS shike
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE shike;

-- ------------------------------------------------------------
-- 用户
-- ------------------------------------------------------------
CREATE TABLE app_user (
  id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  username      VARCHAR(64)     NULL COMMENT 'Web 登录用户名；微信用户可为空',
  password_hash VARCHAR(100)    NULL COMMENT 'BCrypt 哈希；微信用户可为空',
  openid        VARCHAR(64)     NULL COMMENT '微信小程序 openid，后续接入',
  unionid       VARCHAR(64)     NULL COMMENT '微信 unionid，后续接入',
  nickname      VARCHAR(64)     NOT NULL DEFAULT '',
  avatar_url    VARCHAR(500)    NULL,
  status        TINYINT         NOT NULL DEFAULT 1 COMMENT '1=正常, 0=禁用',
  last_login_at DATETIME(3)     NULL,
  created_at    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_app_user_username (username),
  UNIQUE KEY uk_app_user_openid (openid),
  KEY idx_app_user_status (status),
  CONSTRAINT chk_app_user_identity
    CHECK ((username IS NOT NULL AND password_hash IS NOT NULL) OR openid IS NOT NULL)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci
  COMMENT='用户';

-- ------------------------------------------------------------
-- 用户资料（BMR/TDEE 所需）
-- ------------------------------------------------------------
CREATE TABLE user_profile (
  user_id        BIGINT UNSIGNED NOT NULL,
  gender         TINYINT         NOT NULL DEFAULT 0 COMMENT '0=未知, 1=男, 2=女',
  birth_date     DATE            NULL,
  height_cm      DECIMAL(5,1)    NULL,
  weight_kg      DECIMAL(5,1)    NULL,
  activity_level TINYINT         NOT NULL DEFAULT 1 COMMENT '1=久坐 2=轻度 3=中度 4=较高 5=很高',
  goal_type      TINYINT         NOT NULL DEFAULT 2 COMMENT '1=减重 2=维持 3=增重',
  created_at     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                 ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (user_id),
  CONSTRAINT fk_user_profile_user
    FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE CASCADE,
  CONSTRAINT chk_user_profile_gender CHECK (gender IN (0, 1, 2)),
  CONSTRAINT chk_user_profile_activity CHECK (activity_level IN (1, 2, 3, 4, 5)),
  CONSTRAINT chk_user_profile_goal CHECK (goal_type IN (1, 2, 3))
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci
  COMMENT='用户资料';

-- ------------------------------------------------------------
-- 食物库
-- 说明：宏量营养素允许为空；必须能通过 source/source_ref 追溯。
-- ------------------------------------------------------------
CREATE TABLE food_library (
  id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name                VARCHAR(100)    NOT NULL,
  category            VARCHAR(50)     NULL,
  calorie_per_100g    DECIMAL(8,1)    NOT NULL,
  protein_per_100g    DECIMAL(6,1)    NULL,
  carbs_per_100g      DECIMAL(6,1)    NULL,
  fat_per_100g        DECIMAL(6,1)    NULL,
  source              VARCHAR(32)     NOT NULL COMMENT 'SEED / BAIDU / USER',
  source_ref          VARCHAR(500)    NULL COMMENT '数据来源说明/链接/页码',
  verified            TINYINT         NOT NULL DEFAULT 0 COMMENT '1=数据验收通过',
  is_public           TINYINT         NOT NULL DEFAULT 1 COMMENT '1=所有人可见, 0=仅创建者可见',
  created_by          BIGINT UNSIGNED NULL,
  created_at          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                      ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_food_library_name (name),
  KEY idx_food_library_public_name (is_public, name),
  KEY idx_food_library_creator (created_by),
  CONSTRAINT fk_food_library_creator
    FOREIGN KEY (created_by) REFERENCES app_user (id) ON DELETE SET NULL,
  CONSTRAINT chk_food_library_calorie CHECK (calorie_per_100g >= 0)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci
  COMMENT='食物营养库';

-- ------------------------------------------------------------
-- 用户目标
-- ------------------------------------------------------------
CREATE TABLE user_goal (
  user_id               BIGINT UNSIGNED NOT NULL,
  target_mode           VARCHAR(16)     NOT NULL DEFAULT 'AUTO' COMMENT 'AUTO / MANUAL',
  daily_calorie_target  INT             NULL,
  protein_target        DECIMAL(6,1)    NULL,
  carbs_target          DECIMAL(6,1)    NULL,
  fat_target            DECIMAL(6,1)    NULL,
  created_at            DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at            DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                        ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (user_id),
  CONSTRAINT fk_user_goal_user
    FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE CASCADE,
  CONSTRAINT chk_user_goal_mode CHECK (target_mode IN ('AUTO', 'MANUAL'))
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci
  COMMENT='用户营养目标';

-- ------------------------------------------------------------
-- 识别记录
-- 说明：既用于确认时读取服务端候选，也用于评测和排查。
-- ------------------------------------------------------------
CREATE TABLE recognition_log (
  id                       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  recognition_id           CHAR(36)        NOT NULL COMMENT 'UUID，返回给前端，用于确认',
  user_id                  BIGINT UNSIGNED NOT NULL,
  image_hash               CHAR(64)        NOT NULL COMMENT '图片 SHA-256',
  candidates_json          JSON            NOT NULL COMMENT '服务端识别的候选列表',
  cached                   TINYINT         NOT NULL DEFAULT 0 COMMENT '是否命中 Redis 缓存',
  status                   VARCHAR(16)     NOT NULL COMMENT 'SUCCESS / FALLBACK',
  error_code               VARCHAR(64)     NULL,
  latency_ms               INT             NULL,
  selected_candidate_index INT             NULL,
  selected_food_id         BIGINT UNSIGNED NULL,
  created_at               DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at               DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                           ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_recognition_id (recognition_id),
  KEY idx_recognition_user_time (user_id, created_at),
  KEY idx_recognition_hash (image_hash),
  CONSTRAINT fk_recognition_user
    FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE CASCADE,
  CONSTRAINT fk_recognition_food
    FOREIGN KEY (selected_food_id) REFERENCES food_library (id) ON DELETE SET NULL,
  CONSTRAINT chk_recognition_status CHECK (status IN ('SUCCESS', 'FALLBACK'))
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci
  COMMENT='菜品识别审计';

-- ------------------------------------------------------------
-- 饮食记录
-- 说明：保存每 100g 快照和计算结果；历史不受食物库修改影响。
-- ------------------------------------------------------------
CREATE TABLE diet_record (
  id                 BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id            BIGINT UNSIGNED NOT NULL,
  food_id            BIGINT UNSIGNED NULL,
  recognition_id     CHAR(36)        NULL,
  client_request_id  CHAR(36)        NOT NULL COMMENT '前端幂等 UUID',
  food_name          VARCHAR(100)    NOT NULL COMMENT '当时食物名称快照',
  grams              DECIMAL(7,1)    NOT NULL,
  meal_type          VARCHAR(16)     NOT NULL COMMENT 'BREAKFAST / LUNCH / DINNER / SNACK',
  recorded_at        DATETIME(3)     NOT NULL COMMENT 'UTC',
  recorded_date      DATE            NOT NULL COMMENT 'Asia/Shanghai 本地日期',
  calorie_per_100g   DECIMAL(8,1)    NOT NULL,
  protein_per_100g   DECIMAL(6,1)    NULL,
  carbs_per_100g     DECIMAL(6,1)    NULL,
  fat_per_100g       DECIMAL(6,1)    NULL,
  calories           DECIMAL(10,2)   NOT NULL,
  protein_g          DECIMAL(8,2)    NULL,
  carbs_g            DECIMAL(8,2)    NULL,
  fat_g              DECIMAL(8,2)    NULL,
  created_at         DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at         DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                     ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_diet_record_request (user_id, client_request_id),
  KEY idx_diet_record_user_date (user_id, recorded_date),
  KEY idx_diet_record_user_time (user_id, recorded_at),
  KEY idx_diet_record_food (food_id),
  KEY idx_diet_record_recognition (recognition_id),
  CONSTRAINT fk_diet_record_user
    FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE CASCADE,
  CONSTRAINT fk_diet_record_food
    FOREIGN KEY (food_id) REFERENCES food_library (id) ON DELETE SET NULL,
  CONSTRAINT fk_diet_record_recognition
    FOREIGN KEY (recognition_id) REFERENCES recognition_log (recognition_id)
    ON DELETE SET NULL,
  CONSTRAINT chk_diet_record_grams CHECK (grams > 0 AND grams <= 5000),
  CONSTRAINT chk_diet_record_meal
    CHECK (meal_type IN ('BREAKFAST', 'LUNCH', 'DINNER', 'SNACK'))
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci
  COMMENT='饮食记录';

-- ------------------------------------------------------------
-- AI 咨询日志
-- ------------------------------------------------------------
CREATE TABLE consult_log (
  id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id         BIGINT UNSIGNED NOT NULL,
  question        TEXT            NOT NULL,
  answer          TEXT            NULL,
  context_json    JSON            NULL COMMENT '当时注入模型的当日摘要',
  model           VARCHAR(64)     NULL,
  prompt_version  VARCHAR(32)     NULL,
  prompt_tokens   INT             NULL,
  completion_tokens INT           NULL,
  status          VARCHAR(16)     NOT NULL COMMENT 'SUCCESS / FAILED',
  error_message   VARCHAR(500)    NULL,
  created_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_consult_user_time (user_id, created_at),
  CONSTRAINT fk_consult_user
    FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE CASCADE,
  CONSTRAINT chk_consult_status CHECK (status IN ('SUCCESS', 'FAILED'))
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci
  COMMENT='AI 咨询审计';
