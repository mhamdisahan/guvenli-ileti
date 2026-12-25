package com.guvenliileti.kripto.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import com.guvenliileti.kripto.model.response.GeneralResponse;
import com.guvenliileti.kripto.service.LoginService;
import com.guvenliileti.kripto.service.impl.RevokedAuthTokenService;

import java.io.IOException;

@Component
public class ApiAuthenticationInterceptor implements HandlerInterceptor {
    public static final String AUTHENTICATED_USERNAME = "authenticatedUsername";

    private final LoginService loginService;
    private final ObjectMapper objectMapper;
    private final RevokedAuthTokenService revokedAuthTokenService;

    public ApiAuthenticationInterceptor(
            LoginService loginService,
            ObjectMapper objectMapper,
            RevokedAuthTokenService revokedAuthTokenService) {
        this.loginService = loginService;
        this.objectMapper = objectMapper;
        this.revokedAuthTokenService = revokedAuthTokenService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")
                || authorization.length() <= "Bearer ".length()) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "Oturum doğrulanamadı.");
            return false;
        }

        String token = authorization.substring("Bearer ".length()).trim();
        if (token.isEmpty() || token.length() > 8192) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "Oturum doğrulanamadı.");
            return false;
        }

        if (revokedAuthTokenService.isRevoked(token)) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "Oturum geçersiz veya süresi dolmuş.");
            return false;
        }

        GeneralResponse validation = loginService.validate(token);
        if (validation == null || !validation.isBoolValue()) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "Oturum geçersiz veya süresi dolmuş.");
            return false;
        }

        String username = extractUsername(validation.getResponseMessage());
        if (username == null) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "Oturum kimliği doğrulanamadı.");
            return false;
        }
        request.setAttribute(AUTHENTICATED_USERNAME, username);
        return true;
    }

    private String extractUsername(String identityJson) {
        if (identityJson == null || identityJson.isBlank()) {
            return null;
        }
        try {
            JsonNode identity = objectMapper.readTree(identityJson);
            for (String field : new String[]{"kullaniciAdi", "user_name", "userName", "username"}) {
                JsonNode value = identity.get(field);
                if (value != null && value.isTextual() && !value.asText().isBlank()) {
                    return value.asText();
                }
            }
        } catch (IOException ignored) {
            return null;
        }
        return null;
    }
}
