package com.finscape.commonlib.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseEncryptionTest {

    // Uses the package-private constructor to inject a known 16-char AES-128 key.
    private final DatabaseEncryption enc = new DatabaseEncryption("1234567890abcdef");

    @Test
    void encryptProducesDifferentOutput() {
        String plaintext = "secretpassword";
        String encrypted = enc.encryptPassword(plaintext);
        assertNotNull(encrypted);
        assertNotEquals(plaintext, encrypted);
    }

    @Test
    void decryptRestoresOriginal() {
        String plaintext = "secretpassword";
        String encrypted = enc.encryptPassword(plaintext);
        assertEquals(plaintext, enc.decryptPassword(encrypted));
    }

    @Test
    void encryptedOutputIsBase64() {
        String encrypted = enc.encryptPassword("test");
        assertDoesNotThrow(() -> java.util.Base64.getDecoder().decode(encrypted));
    }

    @Test
    void missingKeyThrowsIllegalStateException() {
        assertThrows(IllegalStateException.class, () -> new DatabaseEncryption(""));
    }

    @Test
    void invalidKeyLengthThrowsIllegalStateException() {
        // 10 chars — not a valid AES key length
        assertThrows(IllegalStateException.class, () -> new DatabaseEncryption("short12345"));
    }
}
