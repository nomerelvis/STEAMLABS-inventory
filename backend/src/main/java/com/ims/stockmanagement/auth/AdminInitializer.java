package com.ims.stockmanagement.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminInitializer implements ApplicationRunner {
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String email;
    private final String password;
    private final String fullName;

    public AdminInitializer(
            AppUserRepository users,
            PasswordEncoder passwordEncoder,
            @Value("${ADMIN_USERNAME:admin}") String username,
            @Value("${ADMIN_EMAIL:admin@steamlabs.org}") String email,
            @Value("${ADMIN_PASSWORD:}") String password,
            @Value("${ADMIN_FULL_NAME:STEAMLabs Administrator}") String fullName) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.email = email;
        this.password = password;
        this.fullName = fullName;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.findAll().stream().anyMatch(user -> user.getRole() == UserRole.ADMIN)) {
            return;
        }
        if (!password.matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,128}$")) {
            throw new IllegalStateException(
                    "Set ADMIN_PASSWORD to at least 8 characters with uppercase, lowercase, and a digit.");
        }
        users.save(new AppUser(username, email, passwordEncoder.encode(password),
                fullName, UserRole.ADMIN));
    }
}
