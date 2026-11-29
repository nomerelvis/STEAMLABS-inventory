package com.ims.stockmanagement.auth;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final AppUserRepository users;
    private final Environment environment;
    private final boolean devAuthBypass;
    private final String devAuthUsername;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            AppUserRepository users,
            Environment environment,
            @Value("${app.security.dev-auth-bypass:false}") boolean devAuthBypass,
            @Value("${ADMIN_USERNAME:admin}") String devAuthUsername) {
        this.jwtService = jwtService;
        this.users = users;
        this.environment = environment;
        this.devAuthBypass = devAuthBypass;
        this.devAuthUsername = devAuthUsername;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                String username = jwtService.subject(header.substring(7));
                users.findByUsernameIgnoreCase(username)
                        .filter(AppUser::isEnabled)
                        .ifPresent(this::authenticate);
            } catch (JwtException | IllegalArgumentException ignored) {
                SecurityContextHolder.clearContext();
            }
        } else if (isDevAuthBypassRequest(request)) {
            users.findByUsernameIgnoreCase(devAuthUsername)
                    .filter(AppUser::isEnabled)
                    .filter(user -> user.getRole() == UserRole.ADMIN)
                    .ifPresent(this::authenticate);
        }
        chain.doFilter(request, response);
    }

    private boolean isDevAuthBypassRequest(HttpServletRequest request) {
        String path = request.getRequestURI();
        return devAuthBypass
                && environment.matchesProfiles("dev")
                && !environment.matchesProfiles("prod")
                && path.startsWith("/api/v1/")
                && !path.startsWith("/api/v1/auth/");
    }

    private void authenticate(AppUser user) {
        var authentication = new UsernamePasswordAuthenticationToken(
                user.getUsername(),
                null,
                java.util.List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole())));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
