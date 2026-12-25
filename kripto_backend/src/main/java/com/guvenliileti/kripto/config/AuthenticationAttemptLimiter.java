package com.guvenliileti.kripto.config;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;

@Component
public class AuthenticationAttemptLimiter {
    private static final String UPSERT_ATTEMPT = """
            INSERT INTO guvenli_ileti.auth_attempt_limits
                (action, username_hash, window_start, attempt_count, updated_at)
            VALUES (?, ?, to_timestamp(
                        floor(extract(epoch FROM CURRENT_TIMESTAMP) * 1000 / ?) * ? / 1000.0
                    ), 1, CURRENT_TIMESTAMP)
            ON CONFLICT (action, username_hash, window_start)
            DO UPDATE SET attempt_count = guvenli_ileti.auth_attempt_limits.attempt_count + 1,
                          updated_at = CURRENT_TIMESTAMP
            WHERE guvenli_ileti.auth_attempt_limits.attempt_count < ?
            RETURNING attempt_count
            """;

    private final JdbcTemplate jdbcTemplate;

    public AuthenticationAttemptLimiter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean allow(String action, String username, int limit, Duration window) {
        if (action == null || action.isBlank() || action.length() > 32
                || username == null || username.isBlank() || username.length() > 256
                || limit < 1 || window == null || window.isZero() || window.isNegative()) {
            return false;
        }

        long windowMillis = window.toMillis();
        if (windowMillis < 1) {
            return false;
        }
        String normalizedUsername = username.strip().toLowerCase(Locale.ROOT);
        String usernameHash = sha256(normalizedUsername);
        return !jdbcTemplate.query(
                UPSERT_ATTEMPT,
                (resultSet, rowNumber) -> resultSet.getInt(1),
                action,
                usernameHash,
                windowMillis,
                windowMillis,
                limit
        ).isEmpty();
    }

    @Scheduled(fixedDelayString = "${auth.rate-limit-cleanup-interval-ms:3600000}")
    public void removeExpiredAttempts() {
        jdbcTemplate.update("""
                DELETE FROM guvenli_ileti.auth_attempt_limits
                WHERE window_start < CURRENT_TIMESTAMP - INTERVAL '2 days'
                """);
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
