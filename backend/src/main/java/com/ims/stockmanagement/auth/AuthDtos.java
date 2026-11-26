package com.ims.stockmanagement.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank @Size(max = 80) String username,
            @NotBlank @Size(max = 128) String password) {
    }

    public record UserSummary(
            Long id,
            String username,
            String email,
            String fullName,
            UserRole role,
            boolean enabled) {
        static UserSummary from(AppUser user) {
            return new UserSummary(user.getId(), user.getUsername(), user.getEmail(),
                    user.getFullName(), user.getRole(), user.isEnabled());
        }
    }

    public record TokenResponse(String accessToken, String tokenType, long expiresIn, UserSummary user) {
    }

    public record CreateUserRequest(
            @NotBlank @Size(max = 80) String username,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 128)
            @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$",
                    message = "Password must include uppercase, lowercase, and a digit")
            String password,
            @NotBlank @Size(max = 160) String fullName,
            @NotNull UserRole role) {
    }

    public record UpdateUserRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 160) String fullName) {
    }

    public record UpdateRoleRequest(@NotNull UserRole role) {
    }

    public record UpdateEnabledRequest(@NotNull Boolean enabled) {
    }
}
