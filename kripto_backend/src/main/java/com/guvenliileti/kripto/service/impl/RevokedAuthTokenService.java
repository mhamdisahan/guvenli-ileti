package com.guvenliileti.kripto.service.impl;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import com.guvenliileti.kripto.entity.smscode.RevokedAuthToken;
import com.guvenliileti.kripto.repository.jpa.kripto.RevokedAuthTokenRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;

@Service
public class RevokedAuthTokenService {
    private final RevokedAuthTokenRepository repository;
    private final Clock clock;

    @Autowired
    public RevokedAuthTokenService(RevokedAuthTokenRepository repository) {
        this(repository, Clock.systemUTC());
    }

    RevokedAuthTokenService(RevokedAuthTokenRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public boolean isRevoked(String token) {
        if (token == null || token.isBlank() || token.length() > 8192) {
            return false;
        }
        return repository.existsByTokenHashAndExpiresAtAfter(hash(token), clock.instant());
    }

    @Transactional
    public void revoke(String token, Instant expiresAt) {
        Instant now = clock.instant();
        if (token == null || token.isBlank() || token.length() > 8192
                || expiresAt == null || !expiresAt.isAfter(now)) {
            throw new IllegalArgumentException("Token expiration is invalid.");
        }

        String tokenHash = hash(token);
        if (!repository.existsById(tokenHash)) {
            repository.save(new RevokedAuthToken(tokenHash, expiresAt, now));
        }
    }

    @Scheduled(fixedDelayString = "${auth.revoked-token-cleanup-interval-ms:3600000}")
    @Transactional
    public void removeExpiredTokens() {
        repository.deleteByExpiresAtBefore(clock.instant());
    }

    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            try {
                return HexFormat.of().formatHex(digest);
            } finally {
                java.util.Arrays.fill(digest, (byte) 0);
            }
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
