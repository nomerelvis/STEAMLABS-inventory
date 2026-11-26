package com.ims.stockmanagement.auth;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public AuthDtos.TokenResponse login(
            @Valid @RequestBody AuthDtos.LoginRequest request,
            HttpServletResponse response) {
        return writeSession(authService.login(request), response);
    }

    @PostMapping("/refresh")
    public AuthDtos.TokenResponse refresh(
            @CookieValue(name = AuthService.REFRESH_COOKIE, required = false) String refreshToken,
            HttpServletResponse response) {
        return writeSession(authService.refresh(refreshToken), response);
    }

    @PostMapping("/logout")
    public void logout(
            @CookieValue(name = AuthService.REFRESH_COOKIE, required = false) String refreshToken,
            HttpServletResponse response) {
        authService.logout(refreshToken);
        response.addHeader(HttpHeaders.SET_COOKIE, expiredCookie().toString());
    }

    private AuthDtos.TokenResponse writeSession(
            AuthService.SessionTokens session, HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(AuthService.REFRESH_COOKIE, session.refreshToken())
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .path(AuthService.REFRESH_COOKIE_PATH)
                .maxAge(authService.refreshLifetime())
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return session.response();
    }

    private ResponseCookie expiredCookie() {
        return ResponseCookie.from(AuthService.REFRESH_COOKIE, "")
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .path(AuthService.REFRESH_COOKIE_PATH)
                .maxAge(0)
                .build();
    }
}
