package com.ims.stockmanagement.auth;

import com.ims.stockmanagement.common.PageResponse;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class UserController {
    private final UserService userService;
    private final AppUserRepository users;

    public UserController(UserService userService, AppUserRepository users) {
        this.userService = userService;
        this.users = users;
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<AuthDtos.UserSummary> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "username,asc") String sort) {
        return userService.list(page, size, sort);
    }

    @PostMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthDtos.UserSummary create(
            @Valid @RequestBody AuthDtos.CreateUserRequest request, Principal principal) {
        return userService.create(request, principal.getName());
    }

    @GetMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public AuthDtos.UserSummary get(@PathVariable long id) {
        return userService.get(id);
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public AuthDtos.UserSummary update(
            @PathVariable long id,
            @Valid @RequestBody AuthDtos.UpdateUserRequest request,
            Principal principal) {
        return userService.update(id, request, principal.getName());
    }

    @PutMapping("/users/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public AuthDtos.UserSummary updateRole(
            @PathVariable long id,
            @Valid @RequestBody AuthDtos.UpdateRoleRequest request,
            Principal principal) {
        return userService.updateRole(id, request, principal.getName());
    }

    @PutMapping("/users/{id}/enabled")
    @PreAuthorize("hasRole('ADMIN')")
    public AuthDtos.UserSummary updateEnabled(
            @PathVariable long id,
            @Valid @RequestBody AuthDtos.UpdateEnabledRequest request,
            Principal principal) {
        return userService.updateEnabled(id, request, principal.getName());
    }

    @GetMapping("/users/me")
    public AuthDtos.UserSummary me(Principal principal) {
        return users.findByUsernameIgnoreCase(principal.getName())
                .map(AuthDtos.UserSummary::from)
                .orElseThrow(() -> new com.ims.stockmanagement.common.ApiException(
                        HttpStatus.NOT_FOUND, "User not found."));
    }

    @PutMapping("/users/me")
    public AuthDtos.UserSummary updateMe(
            Principal principal, @Valid @RequestBody AuthDtos.UpdateUserRequest request) {
        AppUser user = users.findByUsernameIgnoreCase(principal.getName())
                .orElseThrow(() -> new com.ims.stockmanagement.common.ApiException(
                        HttpStatus.NOT_FOUND, "User not found."));
        return userService.update(user.getId(), request, principal.getName());
    }
}
