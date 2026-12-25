package com.guvenliileti.kripto.service.impl.DB.sms;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

@Component
public class AuthChallengeCrypto {
    private static final String TOKEN_PREFIX = "enc:v1:";
    private static final String MESSAGE_KEY_PREFIX = "msgkey:v1:";
    private static final String SMS_PREFIX = "sms:v1:";
    private static final int NONCE_LENGTH = 12;
    private static final SecureRandom RANDOM = new SecureRandom();

    @Value("${auth.challenge-secret:}")
    private String secret;

    public String hashOtp(String username, String otp) {
        byte[] key = deriveKey("otp-hmac-v1");
        byte[] code = otp.getBytes(StandardCharsets.US_ASCII);
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            mac.update(normalizeUsername(username).getBytes(StandardCharsets.UTF_8));
            mac.update((byte) 0);
            return Base64.getEncoder().encodeToString(mac.doFinal(code));
        } catch (Exception exception) {
            throw new IllegalStateException("Authentication challenge could not be protected.", exception);
        } finally {
            java.util.Arrays.fill(key, (byte) 0);
            java.util.Arrays.fill(code, (byte) 0);
        }
    }

    public boolean matchesOtp(String username, String otp, String storedHash) {
        if (storedHash == null) {
            return false;
        }
        try {
            byte[] expected = Base64.getDecoder().decode(hashOtp(username, otp));
            byte[] actual = Base64.getDecoder().decode(storedHash);
            try {
                return MessageDigest.isEqual(expected, actual);
            } finally {
                java.util.Arrays.fill(expected, (byte) 0);
                java.util.Arrays.fill(actual, (byte) 0);
            }
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    public String encryptToken(String token) {
        return encryptValue(token, "upstream-token-aes-v1", TOKEN_PREFIX);
    }

    public String decryptToken(String storedToken) {
        return decryptValue(storedToken, "upstream-token-aes-v1", TOKEN_PREFIX);
    }

    public String encryptMessageKey(String key) {
        return encryptValue(key, "message-key-aes-v1", MESSAGE_KEY_PREFIX);
    }

    public String decryptMessageKey(String storedKey) {
        return decryptValue(storedKey, "message-key-aes-v1", MESSAGE_KEY_PREFIX);
    }

    public String encryptOutboxMessage(String message) {
        return encryptValue(message, "sms-outbox-aes-v1", SMS_PREFIX);
    }

    public String decryptOutboxMessage(String encryptedMessage) {
        return decryptValue(encryptedMessage, "sms-outbox-aes-v1", SMS_PREFIX);
    }

    private String encryptValue(String value, String purpose, String prefix) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Protected value is missing.");
        }
        byte[] key = deriveKey(purpose);
        byte[] nonce = new byte[NONCE_LENGTH];
        RANDOM.nextBytes(nonce);
        byte[] clearBytes = value.getBytes(StandardCharsets.UTF_8);
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
            cipher.updateAAD(prefix.getBytes(StandardCharsets.US_ASCII));
            byte[] encrypted = cipher.doFinal(clearBytes);
            byte[] payload = ByteBuffer.allocate(nonce.length + encrypted.length)
                    .put(nonce).put(encrypted).array();
            try {
                return prefix + Base64.getEncoder().encodeToString(payload);
            } finally {
                java.util.Arrays.fill(encrypted, (byte) 0);
                java.util.Arrays.fill(payload, (byte) 0);
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Protected value could not be encrypted.", exception);
        } finally {
            java.util.Arrays.fill(key, (byte) 0);
            java.util.Arrays.fill(nonce, (byte) 0);
            java.util.Arrays.fill(clearBytes, (byte) 0);
        }
    }

    private String decryptValue(String storedValue, String purpose, String prefix) {
        if (storedValue == null || !storedValue.startsWith(prefix)) {
            throw new IllegalStateException("Stored value is not encrypted.");
        }
        byte[] key = deriveKey(purpose);
        byte[] payload = null;
        byte[] nonce = null;
        byte[] ciphertext = null;
        try {
            payload = Base64.getDecoder().decode(storedValue.substring(prefix.length()));
            if (payload.length <= NONCE_LENGTH + 16) {
                throw new IllegalStateException("Stored value is invalid.");
            }
            nonce = java.util.Arrays.copyOfRange(payload, 0, NONCE_LENGTH);
            ciphertext = java.util.Arrays.copyOfRange(payload, NONCE_LENGTH, payload.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
            cipher.updateAAD(prefix.getBytes(StandardCharsets.US_ASCII));
            byte[] cleartext = cipher.doFinal(ciphertext);
            try {
                return new String(cleartext, StandardCharsets.UTF_8);
            } finally {
                java.util.Arrays.fill(cleartext, (byte) 0);
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Stored value could not be decrypted.", exception);
        } finally {
            java.util.Arrays.fill(key, (byte) 0);
            if (payload != null) java.util.Arrays.fill(payload, (byte) 0);
            if (nonce != null) java.util.Arrays.fill(nonce, (byte) 0);
            if (ciphertext != null) java.util.Arrays.fill(ciphertext, (byte) 0);
        }
    }

    private byte[] deriveKey(String purpose) {
        if (secret == null || secret.length() < 32) {
            throw new IllegalStateException("AUTH_CHALLENGE_SECRET must contain at least 32 characters.");
        }
        byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(purpose.getBytes(StandardCharsets.US_ASCII));
            digest.update((byte) 0);
            return digest.digest(secretBytes);
        } catch (Exception exception) {
            throw new IllegalStateException("Authentication challenge key is unavailable.", exception);
        } finally {
            java.util.Arrays.fill(secretBytes, (byte) 0);
        }
    }

    private String normalizeUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username is required.");
        }
        return username.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
