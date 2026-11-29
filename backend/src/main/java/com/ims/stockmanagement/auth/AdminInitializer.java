package com.ims.stockmanagement.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.core.env.Environment;

@Component
public class AdminInitializer implements ApplicationRunner {
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String email;
    private final String password;
    private final String fullName;
    private final boolean resetPassword;
    private final Environment environment;

    public AdminInitializer(
            AppUserRepository users,
            PasswordEncoder passwordEncoder,
            Environment environment,
            @Value("${ADMIN_USERNAME:admin}") String username,
            @Value("${ADMIN_EMAIL:admin@steamlabs.org}") String email,
            @Value("${ADMIN_PASSWORD:}") String password,
            @Value("${ADMIN_FULL_NAME:STEAMLabs Administrator}") String fullName,
            @Value("${ADMIN_PASSWORD_RESET:false}") boolean resetPassword) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
        this.username = username;
        this.email = email;
        this.password = password;
        this.fullName = fullName;
        this.resetPassword = resetPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (resetPassword) {
            if (!environment.matchesProfiles("dev")) {
                throw new IllegalStateException("ADMIN_PASSWORD_RESET is only available with the dev profile.");
            }
            validatePassword();
            AppUser admin = users.findByUsernameIgnoreCase(username)
                    .filter(user -> user.getRole() == UserRole.ADMIN)
                    .orElseThrow(() -> new IllegalStateException(
                            "No admin account matches ADMIN_USERNAME for password reset."));
            admin.setPasswordHash(passwordEncoder.encode(password));
            admin.setFailedLoginAttempts(0);
            admin.setLockedUntil(null);
            return;
        }
        if (users.findAll().stream().anyMatch(user -> user.getRole() == UserRole.ADMIN)) {
            return;
        }
        validatePassword();
        users.save(new AppUser(username, email, passwordEncoder.encode(password),
                fullName, UserRole.ADMIN));
    }

    private void validatePassword() {
        if (!password.matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,128}$")) {
            throw new IllegalStateException(
                    "Set ADMIN_PASSWORD to at least 8 characters with uppercase, lowercase, and a digit.");
        }
    }
}
