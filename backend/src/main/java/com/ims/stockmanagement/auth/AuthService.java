package com.ims.stockmanagement.auth;

import com.ims.stockmanagement.common.ApiException;
import com.ims.stockmanagement.audit.AuditService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    public static final String REFRESH_COOKIE = "steamlabs_refresh";
    public static final String REFRESH_COOKIE_PATH = "/api/v1/auth";
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final Duration LOCKOUT = Duration.ofMinutes(15);

    private final AppUserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService audit;
    private final Duration refreshLifetime;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(
            AppUserRepository users,
            RefreshTokenRepository refreshTokens,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuditService audit,
            @Value("${security.jwt.refresh-token-days:7}") long refreshTokenDays) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.audit = audit;
        this.refreshLifetime = Duration.ofDays(refreshTokenDays);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public SessionTokens login(AuthDtos.LoginRequest request) {
        AppUser user = users.lockByUsername(request.username()).orElse(null);
        if (user == null) {
            audit.record(null, "LOGIN_FAILED", "AUTH", null, null, null);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid username or password.");
        }
        Instant now = Instant.now();
        if (!user.isEnabled() || (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now))) {
            audit.record(user.getUsername(), "LOGIN_FAILED", "AUTH_USER", user.getId(), null, null);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid username or password.");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            int failedAttempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(failedAttempts);
            if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
                user.setFailedLoginAttempts(0);
                user.setLockedUntil(now.plus(LOCKOUT));
            }
            audit.record(user.getUsername(), "LOGIN_FAILED", "AUTH_USER", user.getId(), null, null);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid username or password.");
        }
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        audit.record(user.getUsername(), "LOGIN", "AUTH_USER", user.getId(), null, null);
        return createSession(user);
    }

    @Transactional
    public SessionTokens refresh(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh session is invalid or expired.");
        }
        RefreshToken oldToken = refreshTokens.lockByTokenHash(hash(rawToken))
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED, "Refresh session is invalid or expired."));
        if (oldToken.isRevoked() || !oldToken.getExpiresAt().isAfter(Instant.now())
                || !oldToken.getUser().isEnabled()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh session is invalid or expired.");
        }
        oldToken.revoke();
        audit.record(oldToken.getUser().getUsername(), "TOKEN_REFRESH", "AUTH_USER",
                oldToken.getUser().getId(), null, null);
        return createSession(oldToken.getUser());
    }

    @Transactional
    public void logout(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        refreshTokens.findByTokenHash(hash(rawToken)).ifPresent(token -> {
            token.revoke();
            audit.record(token.getUser().getUsername(), "LOGOUT", "AUTH_USER",
                    token.getUser().getId(), null, null);
        });
    }

    private SessionTokens createSession(AppUser user) {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        String rawRefreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        refreshTokens.save(new RefreshToken(user, hash(rawRefreshToken), Instant.now().plus(refreshLifetime)));
        AuthDtos.TokenResponse response = new AuthDtos.TokenResponse(
                jwtService.issue(user),
                "Bearer",
                Duration.ofMinutes(15).toSeconds(),
                AuthDtos.UserSummary.from(user));
        return new SessionTokens(response, rawRefreshToken);
    }

    private String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }

    public Duration refreshLifetime() {
        return refreshLifetime;
    }

    public record SessionTokens(AuthDtos.TokenResponse response, String refreshToken) {
    }
}
