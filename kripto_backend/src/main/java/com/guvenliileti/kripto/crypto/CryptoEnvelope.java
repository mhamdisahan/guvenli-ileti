package com.guvenliileti.kripto.crypto;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

@Component
public class CryptoEnvelope {
    private static final String VERSION = "GSM2";
    private static final String KDF = "PBKDF2WithHmacSHA256";
    private static final String CIPHER = "AES/GCM/NoPadding";
    private static final int SALT_BYTES = 16;
    private static final int NONCE_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final int KEY_BITS = 256;
    private static final int MIN_ITERATIONS = 100_000;
    private static final int MAX_ITERATIONS = 2_000_000;
    private static final int MIN_KEY_CHARACTERS = 12;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final int iterations;

    public CryptoEnvelope(@Value("${crypto.pbkdf2.iterations:600000}") int iterations) {
        if (iterations < MIN_ITERATIONS || iterations > MAX_ITERATIONS) {
            throw new IllegalArgumentException("PBKDF2 iteration count is outside the supported range.");
        }
        this.iterations = iterations;
    }

    public String encrypt(byte[] plaintext, char[] key1, char[] key2) throws GeneralSecurityException {
        requireKeyParts(key1, key2);
        byte[] salt = new byte[SALT_BYTES];
        byte[] nonce = new byte[NONCE_BYTES];
        SECURE_RANDOM.nextBytes(salt);
        SECURE_RANDOM.nextBytes(nonce);

        byte[] keyBytes = deriveKey(key1, key2, salt, iterations);
        try {
            Cipher cipher = Cipher.getInstance(CIPHER);
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(keyBytes, "AES"),
                    new GCMParameterSpec(TAG_BITS, nonce));
            cipher.updateAAD(aad(iterations));
            byte[] ciphertext = cipher.doFinal(plaintext);
            Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
            return VERSION + "." + iterations + "." + encoder.encodeToString(salt) + "."
                    + encoder.encodeToString(nonce) + "." + encoder.encodeToString(ciphertext);
        } finally {
            java.util.Arrays.fill(keyBytes, (byte) 0);
        }
    }

    public byte[] decrypt(String envelope, char[] key1, char[] key2) throws GeneralSecurityException {
        requireKeyParts(key1, key2);
        if (envelope == null) {
            throw new GeneralSecurityException("Invalid encrypted envelope.");
        }
        String[] parts = envelope.split("\\.", -1);
        if (parts.length != 5 || !VERSION.equals(parts[0])) {
            throw new GeneralSecurityException("Unsupported encrypted envelope.");
        }

        final int envelopeIterations;
        final byte[] salt;
        final byte[] nonce;
        final byte[] ciphertext;
        try {
            envelopeIterations = Integer.parseInt(parts[1]);
            if (envelopeIterations < MIN_ITERATIONS || envelopeIterations > MAX_ITERATIONS) {
                throw new IllegalArgumentException();
            }
            Base64.Decoder decoder = Base64.getUrlDecoder();
            salt = decoder.decode(parts[2]);
            nonce = decoder.decode(parts[3]);
            ciphertext = decoder.decode(parts[4]);
            if (salt.length != SALT_BYTES || nonce.length != NONCE_BYTES || ciphertext.length < 16) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException exception) {
            throw new GeneralSecurityException("Invalid encrypted envelope.");
        }

        byte[] keyBytes = deriveKey(key1, key2, salt, envelopeIterations);
        try {
            Cipher cipher = Cipher.getInstance(CIPHER);
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(keyBytes, "AES"),
                    new GCMParameterSpec(TAG_BITS, nonce));
            cipher.updateAAD(aad(envelopeIterations));
            return cipher.doFinal(ciphertext);
        } finally {
            java.util.Arrays.fill(keyBytes, (byte) 0);
        }
    }

    public int validateEnvelope(String envelope, long maximumPlaintextBytes)
            throws GeneralSecurityException {
        if (envelope == null || maximumPlaintextBytes < 0) {
            throw new GeneralSecurityException("Invalid encrypted envelope.");
        }

        long maximumEnvelopeLength = 4L * ((maximumPlaintextBytes + 18L) / 3L) + 128L;
        if (envelope.length() > maximumEnvelopeLength) {
            throw new GeneralSecurityException("Encrypted envelope exceeds the permitted size.");
        }
        String[] parts = envelope.split("\\.", -1);
        try {
            if (parts.length != 5 || !VERSION.equals(parts[0])) {
                throw new IllegalArgumentException();
            }
            int envelopeIterations = Integer.parseInt(parts[1]);
            if (envelopeIterations < MIN_ITERATIONS || envelopeIterations > MAX_ITERATIONS) {
                throw new IllegalArgumentException();
            }
            Base64.Decoder decoder = Base64.getUrlDecoder();
            byte[] salt = decoder.decode(parts[2]);
            byte[] nonce = decoder.decode(parts[3]);
            byte[] ciphertext = decoder.decode(parts[4]);
            if (salt.length != SALT_BYTES || nonce.length != NONCE_BYTES || ciphertext.length < 16
                    || ciphertext.length - 16L > maximumPlaintextBytes) {
                throw new IllegalArgumentException();
            }
            return (int) (ciphertext.length - 16L);
        } catch (IllegalArgumentException exception) {
            throw new GeneralSecurityException("Invalid encrypted envelope.");
        }
    }

    public static boolean isEnvelope(String value) {
        return value != null && value.startsWith(VERSION + ".");
    }

    private byte[] deriveKey(char[] key1, char[] key2, byte[] salt, int rounds)
            throws GeneralSecurityException {
        String prefix = "GUVENLI-ILETI-KEY-v2:";
        char[] password = new char[prefix.length() + digits(key1.length) + 1 + key1.length
                + 1 + digits(key2.length) + 1 + key2.length];
        int index = 0;
        prefix.getChars(0, prefix.length(), password, index);
        index += prefix.length();
        index = appendLengthAndValue(password, index, key1);
        password[index++] = ':';
        appendLengthAndValue(password, index, key2);

        PBEKeySpec spec = new PBEKeySpec(password, salt, rounds, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance(KDF).generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
            java.util.Arrays.fill(password, '\0');
        }
    }

    private int appendLengthAndValue(char[] target, int offset, char[] value) {
        String length = Integer.toString(value.length);
        length.getChars(0, length.length(), target, offset);
        offset += length.length();
        target[offset++] = ':';
        System.arraycopy(value, 0, target, offset, value.length);
        return offset + value.length;
    }

    private int digits(int value) {
        return Integer.toString(value).length();
    }

    private byte[] aad(int rounds) {
        return (VERSION + ":" + rounds).getBytes(StandardCharsets.US_ASCII);
    }

    private void requireKeyParts(char[] key1, char[] key2) throws GeneralSecurityException {
        if (key1 == null || key2 == null
                || key1.length < MIN_KEY_CHARACTERS || key2.length < MIN_KEY_CHARACTERS
                || key1.length > 1024 || key2.length > 1024) {
            throw new GeneralSecurityException("Both keys must contain 12 to 1024 characters.");
        }
    }
}
