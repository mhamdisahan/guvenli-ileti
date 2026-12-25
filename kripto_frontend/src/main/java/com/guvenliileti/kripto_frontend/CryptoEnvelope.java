package com.guvenliileti.kripto_frontend;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

/** Versioned envelope compatible with the backend CryptoEnvelope implementation. */
final class CryptoEnvelope {
    private static final String VERSION = "GSM2";
    private static final int ROUNDS = Integer.getInteger("crypto.pbkdf2.iterations", 600000);
    private static final SecureRandom RANDOM = new SecureRandom();
    static {
        if (ROUNDS < 100000 || ROUNDS > 2000000) throw new IllegalArgumentException("PBKDF2 iteration count is outside the supported range.");
    }
    static String encrypt(byte[] clear, char[] first, char[] second) throws Exception {
        requireKeys(first, second);
        byte[] salt = new byte[16], nonce = new byte[12]; RANDOM.nextBytes(salt); RANDOM.nextBytes(nonce);
        byte[] key = derive(first, second, salt, ROUNDS);
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
            cipher.updateAAD((VERSION + ":" + ROUNDS).getBytes(StandardCharsets.US_ASCII));
            Base64.Encoder enc = Base64.getUrlEncoder().withoutPadding();
            return VERSION + "." + ROUNDS + "." + enc.encodeToString(salt) + "." + enc.encodeToString(nonce) + "." + enc.encodeToString(cipher.doFinal(clear));
        } finally { Arrays.fill(key, (byte) 0); }
    }
    static byte[] decrypt(String envelope, char[] first, char[] second) throws Exception {
        requireKeys(first, second);
        String[] parts = envelope.split("\\.", -1);
        if (parts.length != 5 || !VERSION.equals(parts[0])) throw new IllegalArgumentException("Desteklenmeyen şifreli kayıt biçimi.");
        int rounds = Integer.parseInt(parts[1]);
        if (rounds < 100000 || rounds > 2000000) throw new IllegalArgumentException("Şifreleme ayarı geçersiz.");
        Base64.Decoder dec = Base64.getUrlDecoder(); byte[] salt = dec.decode(parts[2]), nonce = dec.decode(parts[3]), data = dec.decode(parts[4]);
        if (salt.length != 16 || nonce.length != 12 || data.length < 16) throw new IllegalArgumentException("Şifreli kayıt bozuk.");
        byte[] key = derive(first, second, salt, rounds);
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
            cipher.updateAAD((VERSION + ":" + rounds).getBytes(StandardCharsets.US_ASCII));
            return cipher.doFinal(data);
        } finally { Arrays.fill(key, (byte) 0); }
    }
    private static byte[] derive(char[] first, char[] second, byte[] salt, int rounds) throws Exception {
        char[] prefix = "GUVENLI-ILETI-KEY-v2:".toCharArray();
        char[] firstLength = Integer.toString(first.length).toCharArray();
        char[] secondLength = Integer.toString(second.length).toCharArray();
        char[] password = new char[prefix.length + firstLength.length + secondLength.length + first.length + second.length + 3];
        int offset = 0;
        offset = append(password, offset, prefix); offset = append(password, offset, firstLength);
        password[offset++] = ':'; offset = append(password, offset, first);
        password[offset++] = ':'; offset = append(password, offset, secondLength);
        password[offset++] = ':'; append(password, offset, second);
        PBEKeySpec spec = new PBEKeySpec(password, salt, rounds, 256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        finally {
            spec.clearPassword(); Arrays.fill(password, '\0'); Arrays.fill(firstLength, '\0'); Arrays.fill(secondLength, '\0');
        }
    }
    private static int append(char[] target, int offset, char[] value) {
        System.arraycopy(value, 0, target, offset, value.length); return offset + value.length;
    }
    private static void requireKeys(char[] a, char[] b) {
        if (a == null || b == null || a.length < 6 || b.length < 6 || a.length > 1024 || b.length > 1024)
            throw new IllegalArgumentException("Her iki anahtar da 6–1024 karakter olmalıdır.");
    }
}
