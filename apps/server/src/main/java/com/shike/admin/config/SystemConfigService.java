package com.shike.admin.config;

import com.shike.admin.dto.ConfigItem;
import com.shike.admin.dto.ConfigListData;
import com.shike.common.api.ErrorCode;
import com.shike.common.exception.ApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class SystemConfigService implements ApplicationRunner {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Shanghai");

    private record DefaultConfig(
            String key,
            String category,
            String description,
            boolean secret,
            String defaultValue,
            String envName
    ) {
    }

    private static final List<DefaultConfig> DEFAULTS = List.of(
            new DefaultConfig("llm.base-url", "AI 服务", "AI 服务接口地址",
                    false, "https://api.deepseek.com", null),
            new DefaultConfig("llm.model", "AI 服务", "AI 模型名称",
                    false, "deepseek-chat", null),
            new DefaultConfig("llm.api-key", "AI 服务", "DeepSeek API Key",
                    true, "", "LLM_API_KEY"),
            new DefaultConfig("llm.max-tokens", "AI 服务", "单次回答最大 token 数",
                    false, "2000", null),
            new DefaultConfig("consult.user-daily-limit", "AI 服务", "普通用户每日 AI 咨询次数",
                    false, "10", null),
            new DefaultConfig("baidu.api-key", "图片识别", "百度图片识别 API Key",
                    true, "", "BAIDU_API_KEY"),
            new DefaultConfig("baidu.secret-key", "图片识别", "百度图片识别 Secret Key",
                    true, "", "BAIDU_SECRET_KEY"),
            new DefaultConfig("wechat.app-id", "微信小程序", "微信小程序 AppID",
                    false, "", null),
            new DefaultConfig("wechat.app-secret", "微信小程序", "微信小程序 AppSecret",
                    true, "", null),
            new DefaultConfig("wechat.request-domain", "微信小程序", "微信小程序请求域名",
                    false, "https://example.com", null),
            new DefaultConfig("cors.allowed-origins", "系统运行", "跨域允许来源（逗号分隔）",
                    false, "http://localhost:*,http://127.0.0.1:*", null),
            new DefaultConfig("upload.max-size-mb", "系统运行", "上传图片大小上限（MB）",
                    false, "5", null)
    );

    private static final List<String> CATEGORIES = List.of("AI 服务", "图片识别", "微信小程序", "系统运行");

    private final SystemConfigMapper systemConfigMapper;
    private final SecretCipher secretCipher;

    /** 缓存中 config_value 始终为明文；secret 项仅在写库时加密。 */
    private final Map<String, SystemConfig> cache = new ConcurrentHashMap<>();

    @Override
    public void run(ApplicationArguments args) {
        initialize();
    }

    /**
     * 首次启动时为缺失的默认键写入默认值（secret 项存密文），并把全部配置载入内存缓存。
     */
    public void initialize() {
        for (DefaultConfig def : DEFAULTS) {
            SystemConfig existing = systemConfigMapper.selectById(def.key());
            if (existing == null) {
                String plain = resolveDefaultValue(def);
                LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
                SystemConfig entity = buildEntity(def, plain);
                entity.setUpdatedAt(now);
                systemConfigMapper.insert(entity);
                cache.put(def.key(), plainEntity(def, plain, now));
            } else {
                cache.put(def.key(), toPlainEntity(existing));
            }
        }
    }

    /**
     * 读取配置明文值；secret 项自动解密。供 llm / 图片识别等模块稳定调用。
     */
    public String get(String key) {
        SystemConfig cached = cache.get(key);
        if (cached != null) {
            return cached.getConfigValue();
        }
        SystemConfig db = systemConfigMapper.selectById(key);
        if (db == null) {
            return null;
        }
        SystemConfig plain = toPlainEntity(db);
        cache.put(key, plain);
        return plain.getConfigValue();
    }

    public int getInt(String key, int defaultValue) {
        String value = get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            log.warn("Invalid integer config value for key: {}", key);
            return defaultValue;
        }
    }

    public ConfigItem put(String key, String value, Long operatorId) {
        DefaultConfig def = findDefault(key);
        if (def == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "配置项不存在");
        }
        String normalized = value == null ? "" : value;
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        SystemConfig entity = buildEntity(def, normalized);
        entity.setUpdatedBy(operatorId);
        entity.setUpdatedAt(now);
        if (systemConfigMapper.selectById(key) == null) {
            systemConfigMapper.insert(entity);
        } else {
            systemConfigMapper.updateById(entity);
        }
        cache.put(key, plainEntity(def, normalized, now, operatorId));
        return toView(key);
    }

    public ConfigListData list() {
        List<ConfigItem> items = DEFAULTS.stream()
                .map(def -> toView(def.key()))
                .toList();
        return new ConfigListData(items, CATEGORIES);
    }

    private ConfigItem toView(String key) {
        DefaultConfig def = findDefault(key);
        String plain = get(key);
        String masked = def.secret() ? mask(plain) : null;
        SystemConfig cached = cache.get(key);
        OffsetDateTime updatedAt = cached == null
                ? null
                : toOffsetDateTime(cached.getUpdatedAt());
        return new ConfigItem(
                key,
                def.category(),
                def.description(),
                def.secret(),
                def.secret() ? null : plain,
                masked,
                restartRequired(key),
                updatedAt
        );
    }

    private String mask(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        if (value.length() <= 4) {
            return "******";
        }
        return value.substring(0, 4) + "****";
    }

    private boolean restartRequired(String key) {
        return key.startsWith("cors.") || key.startsWith("upload.") || key.startsWith("wechat.");
    }

    private DefaultConfig findDefault(String key) {
        return DEFAULTS.stream()
                .filter(def -> def.key().equals(key))
                .findFirst()
                .orElse(null);
    }

    private String resolveDefaultValue(DefaultConfig def) {
        if (def.envName() != null) {
            String env = System.getenv(def.envName());
            if (env != null && !env.isBlank()) {
                return env;
            }
        }
        return def.defaultValue();
    }

    private SystemConfig buildEntity(DefaultConfig def, String plain) {
        SystemConfig entity = new SystemConfig();
        entity.setConfigKey(def.key());
        entity.setConfigValue(def.secret() ? secretCipher.encrypt(plain) : plain);
        entity.setCategory(def.category());
        entity.setDescription(def.description());
        entity.setIsSecret(def.secret() ? 1 : 0);
        return entity;
    }

    private SystemConfig plainEntity(DefaultConfig def, String plain, LocalDateTime updatedAt) {
        return plainEntity(def, plain, updatedAt, null);
    }

    private SystemConfig plainEntity(
            DefaultConfig def,
            String plain,
            LocalDateTime updatedAt,
            Long updatedBy
    ) {
        SystemConfig entity = new SystemConfig();
        entity.setConfigKey(def.key());
        entity.setConfigValue(plain);
        entity.setCategory(def.category());
        entity.setDescription(def.description());
        entity.setIsSecret(def.secret() ? 1 : 0);
        entity.setUpdatedAt(updatedAt);
        entity.setUpdatedBy(updatedBy);
        return entity;
    }

    private SystemConfig toPlainEntity(SystemConfig db) {
        SystemConfig plain = new SystemConfig();
        plain.setConfigKey(db.getConfigKey());
        plain.setCategory(db.getCategory());
        plain.setDescription(db.getDescription());
        plain.setIsSecret(db.getIsSecret());
        plain.setUpdatedBy(db.getUpdatedBy());
        plain.setUpdatedAt(db.getUpdatedAt());
        boolean secret = db.getIsSecret() != null && db.getIsSecret() == 1;
        plain.setConfigValue(secret && db.getConfigValue() != null
                ? secretCipher.decrypt(db.getConfigValue())
                : db.getConfigValue());
        return plain;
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
