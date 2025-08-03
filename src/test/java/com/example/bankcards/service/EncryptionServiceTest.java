package com.example.bankcards.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class EncryptionServiceTest {

    private EncryptionService encryptionService;

    @BeforeEach
    void setUp() {
        encryptionService = new EncryptionService();
        String testSecretKey = EncryptionService.generateSecretKey();
        ReflectionTestUtils.setField(encryptionService, "secretKeyString", testSecretKey);
    }

    @Test
    void encrypt_ShouldEncryptText() {
        String plainText = "1234567890123456";

        String encrypted = encryptionService.encrypt(plainText);

        assertNotNull(encrypted);
        assertNotEquals(plainText, encrypted);
    }

    @Test
    void decrypt_ShouldDecryptText() {
        String plainText = "1234567890123456";
        String encrypted = encryptionService.encrypt(plainText);

        String decrypted = encryptionService.decrypt(encrypted);

        assertEquals(plainText, decrypted);
    }

    @Test
    void maskCardNumber_ShouldMaskCorrectly() {
        String cardNumber = "1234567890123456";

        String masked = encryptionService.maskCardNumber(cardNumber);

        assertEquals("**** **** **** 3456", masked);
    }

    @Test
    void maskCardNumber_WhenShortNumber_ShouldReturnStars() {
        String cardNumber = "123";

        String masked = encryptionService.maskCardNumber(cardNumber);

        assertEquals("****", masked);
    }
}
