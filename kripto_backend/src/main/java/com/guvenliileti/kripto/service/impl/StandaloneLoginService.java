package com.guvenliileti.kripto.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import com.guvenliileti.kripto.model.request.LoginRequest;
import com.guvenliileti.kripto.model.request.SmsVerificationRequest;
import com.guvenliileti.kripto.model.response.GeneralResponse;
import com.guvenliileti.kripto.service.LoginService;
import com.guvenliileti.kripto.service.impl.DB.sms.SmsCodeGenelService;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class StandaloneLoginService implements LoginService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final JdbcTemplate db;
    private final SmsCodeGenelService challenges;
    private final ObjectMapper json;
    private final String absentAccountHash = LocalPasswords.hash(UUID.randomUUID().toString().toCharArray());

    private record Account(String passwordHash, UUID loginVersion, long phone, boolean admin) {}

    public StandaloneLoginService(JdbcTemplate db, SmsCodeGenelService challenges, ObjectMapper json) {
        this.db = db;
        this.challenges = challenges;
        this.json = json;
    }

    @Override
    public GeneralResponse getUser(LoginRequest request) {
        String username = request.userName();
        Account account = db.query("""
                SELECT a.password_hash, a.login_version, d.telefon, d.admin
                FROM guvenli_ileti.local_accounts a JOIN guvenli_ileti.sevk_birimleri d ON d.isim = a.username
                WHERE a.username = ? AND a.active
                """, (rs, n) -> new Account(rs.getString(1), rs.getObject(2, UUID.class),
                rs.getLong(3), rs.getLong(4) == 1), username).stream().findFirst().orElse(null);
        char[] password = request.password().toCharArray();
        boolean matches;
        try {
            matches = LocalPasswords.matches(password, account == null ? absentAccountHash : account.passwordHash());
        } finally {
            Arrays.fill(password, '\0');
        }
        if (!matches || account == null || !("USER".equals(request.loginType())
                || ("ADMIN".equals(request.loginType()) && account.admin()))) {
            return response(false, "Kullanıcı adı, parola veya giriş türü geçersiz.");
        }
        byte[] random = new byte[32];
        RANDOM.nextBytes(random);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        try {
            return challenges.sendLoginCode(username, String.valueOf(account.phone()),
                    token + "." + account.loginVersion());
        } catch (IllegalStateException e) {
            return response(false, "Doğrulama kodu gönderilemedi.");
        }
    }

    @Override
    public GeneralResponse authenticate(SmsVerificationRequest request) {
        GeneralResponse checked = challenges.checkSmsCode(request.userName(), request.smsCode());
        if (!checked.isBoolValue()) {
            return checked;
        }
        GeneralResponse consumed = challenges.updateSmsCodeDurum(checked.getResponseMessage());
        if (!consumed.isBoolValue()) {
            return response(false, "SMS kodu doğrulanamadı.");
        }
        String[] parts = consumed.getResponseMessage().split("\\.", 2);
        if (parts.length != 2) {
            return response(false, "SMS kodu doğrulanamadı.");
        }
        int inserted = db.update("""
                INSERT INTO guvenli_ileti.local_sessions (token_hash, username, login_version, expires_at)
                SELECT ?, username, login_version, CURRENT_TIMESTAMP + INTERVAL '1 hour'
                FROM guvenli_ileti.local_accounts
                WHERE username = ? AND active AND login_version::text = ?
                """, digest(parts[0]), request.userName(), parts[1]);
        return inserted == 1 ? response(true, parts[0]) : response(false, "SMS kodu doğrulanamadı.");
    }

    @Override
    public GeneralResponse validate(String token) {
        if (token == null || !token.matches("[A-Za-z0-9_-]{43}")) {
            return response(false, "Oturum geçersiz veya süresi dolmuş.");
        }
        return db.query("""
                SELECT s.username, s.expires_at, COALESCE(d.admin = 1, FALSE) AS admin
                FROM guvenli_ileti.local_sessions s JOIN guvenli_ileti.local_accounts a USING (username)
                LEFT JOIN guvenli_ileti.sevk_birimleri d ON d.isim = s.username
                WHERE s.token_hash = ? AND s.expires_at > CURRENT_TIMESTAMP
                  AND a.active AND a.login_version = s.login_version
                """, (rs, n) -> response(true, json.createObjectNode().put("username", rs.getString(1))
                .put("admin", rs.getBoolean("admin"))
                .put("expirationTime", rs.getObject(2, OffsetDateTime.class).toInstant().toString()).toString()),
                digest(token)).stream().findFirst().orElseGet(
                () -> response(false, "Oturum geçersiz veya süresi dolmuş."));
    }

    @Scheduled(fixedDelay = 3_600_000)
    public void removeExpiredSessions() {
        db.update("DELETE FROM guvenli_ileti.local_sessions WHERE expires_at <= CURRENT_TIMESTAMP");
    }

    private static String digest(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Session hashing is unavailable.", e);
        }
    }

    private static GeneralResponse response(boolean success, String message) {
        GeneralResponse response = new GeneralResponse();
        response.setBoolValue(success);
        response.setResponseMessage(message);
        return response;
    }
}
