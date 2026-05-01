package com.finscape.commonlib.utils;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

public class DatabaseEncryption {

    private static final String ALGORITHM = "AES";
    private final byte[] key;

    public DatabaseEncryption() {
        String encKey = System.getenv("ENCRYPTION_KEY");
        if (encKey == null || encKey.isBlank()) {
            encKey = System.getProperty("ENCRYPTION_KEY");
        }
        if (encKey == null || encKey.isBlank()) {
            throw new IllegalStateException(
                "ENCRYPTION_KEY is not set. Provide it via environment variable or system property.");
        }
        byte[] keyBytes = encKey.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length != 16 && keyBytes.length != 24 && keyBytes.length != 32) {
            throw new IllegalStateException(
                "ENCRYPTION_KEY must be exactly 16, 24, or 32 characters for AES-128/192/256.");
        }
        this.key = keyBytes;
    }

    // Constructor that accepts an explicit key; used when the caller manages the key externally (tests, custom injection).
    public DatabaseEncryption(String encryptionKey) {
        if (encryptionKey == null || encryptionKey.isBlank()) {
            throw new IllegalStateException(
                "Encryption key cannot be blank.");
        }
        byte[] keyBytes = encryptionKey.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length != 16 && keyBytes.length != 24 && keyBytes.length != 32) {
            throw new IllegalStateException(
                "Encryption key must be exactly 16, 24, or 32 characters for AES-128/192/256.");
        }
        this.key = keyBytes;
    }

    public byte[] encrypt(byte[] plainText) throws Exception {
        SecretKeySpec secretKey = new SecretKeySpec(key, ALGORITHM);
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);
        return cipher.doFinal(plainText);
    }

    public byte[] decrypt(byte[] cipherText) throws Exception {
        SecretKeySpec secretKey = new SecretKeySpec(key, ALGORITHM);
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, secretKey);
        return cipher.doFinal(cipherText);
    }

    public String encryptPassword(String plainText) {
        try {
            byte[] cipherText = encrypt(plainText.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(cipherText);
        } catch (Exception e) {
            throw new RuntimeException("Encryption failed", e);
        }
    }

    public String decryptPassword(String encodedText) {
        try {
            byte[] rawEncrypted = Base64.getDecoder().decode(encodedText);
            byte[] decrypted = decrypt(rawEncrypted);
            return new String(decrypted, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException("Decryption failed", e);
        }
    }
}
