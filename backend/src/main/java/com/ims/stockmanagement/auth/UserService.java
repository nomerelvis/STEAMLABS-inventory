package com.ims.stockmanagement.auth;

import com.ims.stockmanagement.audit.AuditService;
import com.ims.stockmanagement.common.ApiException;
import com.ims.stockmanagement.common.PageResponse;
import java.util.Locale;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuditService audit;

    public UserService(AppUserRepository users, PasswordEncoder passwordEncoder, AuditService audit) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<AuthDtos.UserSummary> list(int page, int size, String sort) {
        Sort ordering = parseSort(sort);
        return PageResponse.from(users.findAll(PageRequest.of(page, size, ordering))
                .map(AuthDtos.UserSummary::from));
    }

    @Transactional
    public AuthDtos.UserSummary create(AuthDtos.CreateUserRequest request, String actor) {
        ensureUnique(request.username(), request.email(), null);
        AppUser user = users.save(new AppUser(
                request.username().trim(),
                request.email().trim().toLowerCase(Locale.ROOT),
                passwordEncoder.encode(request.password()),
                request.fullName().trim(),
                request.role()));
        AuthDtos.UserSummary result = AuthDtos.UserSummary.from(user);
        audit.record(actor, "USER_CREATED", "USER", user.getId(), null, result);
        return result;
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserSummary get(long id) {
        return AuthDtos.UserSummary.from(requireUser(id));
    }

    @Transactional
    public AuthDtos.UserSummary update(long id, AuthDtos.UpdateUserRequest request, String actor) {
        AppUser user = requireUser(id);
        ensureUnique(user.getUsername(), request.email(), id);
        AuthDtos.UserSummary before = AuthDtos.UserSummary.from(user);
        user.setEmail(request.email().trim().toLowerCase(Locale.ROOT));
        user.setFullName(request.fullName().trim());
        AuthDtos.UserSummary after = AuthDtos.UserSummary.from(user);
        audit.record(actor, "USER_UPDATED", "USER", id, before, after);
        return after;
    }

    @Transactional
    public AuthDtos.UserSummary updateRole(long id, AuthDtos.UpdateRoleRequest request, String actor) {
        AppUser user = requireUser(id);
        AuthDtos.UserSummary before = AuthDtos.UserSummary.from(user);
        user.setRole(request.role());
        AuthDtos.UserSummary after = AuthDtos.UserSummary.from(user);
        audit.record(actor, "USER_ROLE_UPDATED", "USER", id, before, after);
        return after;
    }

    @Transactional
    public AuthDtos.UserSummary updateEnabled(
            long id, AuthDtos.UpdateEnabledRequest request, String actor) {
        AppUser user = requireUser(id);
        AuthDtos.UserSummary before = AuthDtos.UserSummary.from(user);
        user.setEnabled(request.enabled());
        AuthDtos.UserSummary after = AuthDtos.UserSummary.from(user);
        audit.record(actor, "USER_ENABLED_UPDATED", "USER", id, before, after);
        return after;
    }

    private AppUser requireUser(long id) {
        return users.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));
    }

    private void ensureUnique(String username, String email, Long currentId) {
        boolean usernameExists = users.findByUsernameIgnoreCase(username)
                .map(user -> !user.getId().equals(currentId))
                .orElse(false);
        boolean emailExists = currentId == null
                ? users.existsByEmailIgnoreCase(email)
                : users.existsByEmailIgnoreCaseAndIdNot(email, currentId);
        if (usernameExists || emailExists) {
            throw new ApiException(HttpStatus.CONFLICT, "Username or email is already in use.");
        }
    }

    private Sort parseSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.by("id").ascending();
        }
        String[] parts = sort.split(",", 2);
        String property = switch (parts[0]) {
            case "id", "username", "email", "fullName", "role", "enabled", "createdAt" -> parts[0];
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported sort field.");
        };
        Sort.Direction direction = parts.length == 2 && parts[1].equalsIgnoreCase("desc")
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        return Sort.by(direction, property);
    }
}
