package com.guvenliileti.kripto.controller;

import org.springframework.beans.factory.annotation.Autowired;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.guvenliileti.kripto.config.AuthenticationAttemptLimiter;
import com.guvenliileti.kripto.model.request.LoginRequest;
import com.guvenliileti.kripto.model.request.SmsVerificationRequest;
import com.guvenliileti.kripto.model.request.SifreliVeriSorgulaRequest;
import com.guvenliileti.kripto.model.response.GeneralResponse;
import com.guvenliileti.kripto.model.response.LoginResponse;
import com.guvenliileti.kripto.service.LoginService;
import com.guvenliileti.kripto.service.SifrelemeService;
import com.guvenliileti.kripto.service.impl.RevokedAuthTokenService;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;

@RestController
@RequestMapping("kripto/login")
public class LoginController {

    @Autowired
    private LoginService loginService;

    @Autowired
    private AuthenticationAttemptLimiter attemptLimiter;
    @Autowired
    private RevokedAuthTokenService revokedAuthTokenService;
    @Autowired
    private ObjectMapper objectMapper;

    @PostMapping("/get-token")
    public ResponseEntity<GeneralResponse> authenticate(@Valid @RequestBody SmsVerificationRequest req) {
        if (req == null || !hasUsableUsername(req.userName())) {
            return ResponseEntity.badRequest().body(rateLimitResponse());
        }
        if (!attemptLimiter.allow("otp", req.userName(), 5, Duration.ofMinutes(5))) {
            return ResponseEntity.status(429).body(rateLimitResponse());
        }
        return ResponseEntity.ok(loginService.authenticate(req));
    }

    @PostMapping("/validate-token")
    public ResponseEntity<GeneralResponse> validate(@RequestBody String token) {
        if (revokedAuthTokenService.isRevoked(token)) {
            return ResponseEntity.ok(response(false, "Oturum geçersiz veya süresi dolmuş."));
        }
        return ResponseEntity.ok(loginService.validate(token));
    }

    @PostMapping("/logout")
    public ResponseEntity<GeneralResponse> logout(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        String token = bearerToken(authorization);
        if (token == null) {
            return ResponseEntity.status(401).body(response(false, "Oturum doğrulanamadı."));
        }
        GeneralResponse validation = loginService.validate(token);
        if (validation == null || !validation.isBoolValue()) {
            return ResponseEntity.status(401).body(response(false, "Oturum doğrulanamadı."));
        }
        Instant expiresAt = tokenExpiration(validation.getResponseMessage());
        if (expiresAt == null || !expiresAt.isAfter(Instant.now())) {
            return ResponseEntity.badRequest().body(response(
                    false, "Oturum süresi kimlik servisinden alınamadı."));
        }
        revokedAuthTokenService.revoke(token, expiresAt);
        return ResponseEntity.ok(response(true, "Oturum kapatıldı."));
    }

    @PostMapping("/get-user")
    public ResponseEntity<GeneralResponse> validate(@Valid @RequestBody LoginRequest req) {
        if (req == null || !hasUsableUsername(req.userName())) {
            return ResponseEntity.badRequest().body(rateLimitResponse());
        }
        if (!attemptLimiter.allow("login", req.userName(), 5, Duration.ofMinutes(15))) {
            return ResponseEntity.status(429).body(rateLimitResponse());
        }
        return ResponseEntity.ok(loginService.getUser(req));
    }

    private boolean hasUsableUsername(String username) {
        return username != null && !username.isBlank() && username.length() <= 256;
    }

    private GeneralResponse rateLimitResponse() {
        GeneralResponse response = new GeneralResponse();
        response.setBoolValue(false);
        response.setResponseMessage("İşlem gerçekleştirilemedi. Lütfen daha sonra tekrar deneyin.");
        return response;
    }

    private String bearerToken(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return null;
        }
        String token = authorization.substring("Bearer ".length()).trim();
        return token.isEmpty() || token.length() > 8192 ? null : token;
    }

    private Instant tokenExpiration(String identityJson) {
        if (identityJson == null || identityJson.isBlank()) {
            return null;
        }
        try {
            JsonNode identity = objectMapper.readTree(identityJson);
            JsonNode expiration = identity.hasNonNull("expirationTime")
                    ? identity.get("expirationTime") : identity.get("exp");
            if (expiration == null || expiration.isNull()) {
                return null;
            }
            if (expiration.canConvertToLong()) {
                return Instant.ofEpochSecond(expiration.asLong());
            }
            if (!expiration.isTextual()) {
                return null;
            }
            String value = expiration.asText();
            try {
                return Instant.parse(value);
            } catch (java.time.format.DateTimeParseException exception) {
                return OffsetDateTime.parse(value).toInstant();
            }
        } catch (java.io.IOException | java.time.format.DateTimeParseException
                 | ArithmeticException exception) {
            return null;
        }
    }

    private GeneralResponse response(boolean success, String message) {
        GeneralResponse response = new GeneralResponse();
        response.setBoolValue(success);
        response.setResponseMessage(message);
        return response;
    }
}
