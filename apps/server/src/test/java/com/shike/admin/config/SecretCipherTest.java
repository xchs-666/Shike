package com.shike.admin.config;

import com.shike.common.api.ErrorCode;
import com.shike.common.exception.ApiException;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SecretCipherTest {

    private final SecretCipher cipher = new SecretCipher("unit-test-master-key-0123456789abcdef");

    @Test
    void encryptThenDecryptRoundTrips() {
        String plaintext = "sk-abcdefghijklmnopqrstuvwxyz-123456";
        String ciphertext = cipher.encrypt(plaintext);

        assertNotEquals(plaintext, ciphertext);
        assertEquals(plaintext, cipher.decrypt(ciphertext));
    }

    @Test
    void samePlaintextProducesDifferentCiphertextWithRandomIv() {
        String first = cipher.encrypt("same-secret-value");
        String second = cipher.encrypt("same-secret-value");

        assertNotEquals(first, second);
        assertEquals("same-secret-value", cipher.decrypt(first));
        assertEquals("same-secret-value", cipher.decrypt(second));
    }

    @Test
    void tamperedCiphertextThrowsInternalError() {
        String ciphertext = cipher.encrypt("top-secret");
        byte[] data = Base64.getDecoder().decode(ciphertext);
        data[data.length - 1] ^= 0x01;

        ApiException exception = assertThrows(ApiException.class,
                () -> cipher.decrypt(Base64.getEncoder().encodeToString(data)));

        assertEquals(ErrorCode.INTERNAL_ERROR, exception.getErrorCode());
    }

    @Test
    void garbageCiphertextThrowsInternalError() {
        ApiException exception = assertThrows(ApiException.class,
                () -> cipher.decrypt("this-is-not-base64!!"));

        assertEquals(ErrorCode.INTERNAL_ERROR, exception.getErrorCode());
    }
}
