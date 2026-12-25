package com.shike.admin.config;

import com.shike.admin.dto.ConfigItem;
import com.shike.admin.dto.ConfigListData;
import com.shike.common.api.ErrorCode;
import com.shike.common.exception.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SystemConfigServiceTest {

    @Mock
    private SystemConfigMapper mapper;

    private SecretCipher cipher;
    private SystemConfigService service;

    @BeforeEach
    void setUp() {
        cipher = new SecretCipher("unit-test-master-key-0123456789abcdef");
        service = new SystemConfigService(mapper, cipher);
        lenient().when(mapper.selectById(anyString())).thenReturn(null);
    }

    @Test
    void initializeInsertsMissingDefaultsIntoCache() {
        service.initialize();

        verify(mapper, times(12)).insert(any(SystemConfig.class));
        assertEquals("https://api.deepseek.com", service.get("llm.base-url"));
        assertEquals("deepseek-chat", service.get("llm.model"));
        assertEquals(10, service.getInt("consult.user-daily-limit", -1));
        assertEquals(2000, service.getInt("llm.max-tokens", -1));
        assertEquals(5, service.getInt("upload.max-size-mb", -1));
        assertEquals("http://localhost:*,http://127.0.0.1:*", service.get("cors.allowed-origins"));
    }

    @Test
    void initializeStoresSecretValuesEncryptedButCachesPlaintext() {
        service.initialize();

        ArgumentCaptor<SystemConfig> captor = ArgumentCaptor.forClass(SystemConfig.class);
        verify(mapper, times(12)).insert(captor.capture());
        SystemConfig llmApiKey = captor.getAllValues().stream()
                .filter(entity -> "llm.api-key".equals(entity.getConfigKey()))
                .findFirst()
                .orElseThrow();

        assertEquals(1, llmApiKey.getIsSecret());
        assertNotEquals(service.get("llm.api-key"), llmApiKey.getConfigValue());
        assertEquals(service.get("llm.api-key"), cipher.decrypt(llmApiKey.getConfigValue()));
    }

    @Test
    void putUpdatesCacheAndPersistsEncryptedSecretWithOperator() {
        service.initialize();
        SystemConfig existing = new SystemConfig();
        existing.setConfigKey("llm.api-key");
        existing.setCategory("AI 服务");
        existing.setDescription("DeepSeek API Key");
        existing.setIsSecret(1);
        existing.setConfigValue(cipher.encrypt("sk-old-key"));
        existing.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        when(mapper.selectById("llm.api-key")).thenReturn(existing);

        ConfigItem updated = service.put("llm.api-key", "sk-abcdefg-new-key", 9L);

        assertEquals("llm.api-key", updated.key());
        assertTrue(updated.isSecret());
        assertNull(updated.value());
        assertEquals("sk-a****", updated.masked());
        assertEquals("sk-abcdefg-new-key", service.get("llm.api-key"));

        ArgumentCaptor<SystemConfig> captor = ArgumentCaptor.forClass(SystemConfig.class);
        verify(mapper).updateById(captor.capture());
        SystemConfig persisted = captor.getValue();
        assertNotEquals("sk-abcdefg-new-key", persisted.getConfigValue());
        assertEquals("sk-abcdefg-new-key", cipher.decrypt(persisted.getConfigValue()));
        assertEquals(9L, persisted.getUpdatedBy());
        assertNotNull(persisted.getUpdatedAt());
    }

    @Test
    void listMasksSecretsMarksRestartRequiredAndReturnsContractShape() {
        service.initialize();

        ConfigListData data = service.list();

        assertEquals(List.of("AI 服务", "图片识别", "微信小程序", "系统运行"), data.categories());
        assertEquals(12, data.items().size());

        ConfigItem llmKey = find(data, "llm.api-key");
        assertTrue(llmKey.isSecret());
        assertNull(llmKey.value());
        assertEquals(mask(service.get("llm.api-key")), llmKey.masked());
        assertFalse(llmKey.restartRequired());

        ConfigItem wechatSecret = find(data, "wechat.app-secret");
        assertTrue(wechatSecret.isSecret());
        assertTrue(wechatSecret.restartRequired());

        ConfigItem cors = find(data, "cors.allowed-origins");
        assertFalse(cors.isSecret());
        assertEquals("http://localhost:*,http://127.0.0.1:*", cors.value());
        assertNull(cors.masked());
        assertTrue(cors.restartRequired());

        ConfigItem llmModel = find(data, "llm.model");
        assertFalse(llmModel.isSecret());
        assertEquals("deepseek-chat", llmModel.value());
        assertFalse(llmModel.restartRequired());

        ConfigItem baiduKey = find(data, "baidu.api-key");
        assertTrue(baiduKey.isSecret());
        assertFalse(baiduKey.restartRequired());
    }

    @Test
    void putUnknownKeyThrowsNotFound() {
        ApiException exception = assertThrows(ApiException.class,
                () -> service.put("unknown.key", "x", 1L));

        assertEquals(ErrorCode.NOT_FOUND, exception.getErrorCode());
        verify(mapper, never()).selectById(anyString());
    }

    private ConfigItem find(ConfigListData data, String key) {
        return data.items().stream()
                .filter(item -> key.equals(item.key()))
                .findFirst()
                .orElseThrow();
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
}
