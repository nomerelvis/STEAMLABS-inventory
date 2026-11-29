package com.ims.stockmanagement.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

class JwtAuthenticationFilterTest {
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticatesTheConfiguredAdminOnlyWhenDevBypassIsEnabledInDev() throws Exception {
        AppUserRepository users = mock(AppUserRepository.class);
        AppUser admin = new AppUser("admin", "admin@localhost", "encoded", "Local Admin", UserRole.ADMIN);
        when(users.findByUsernameIgnoreCase("admin")).thenReturn(Optional.of(admin));

        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(
                mock(JwtService.class),
                users,
                environment("dev"),
                true,
                "admin");

        filter.doFilter(
                apiRequest(),
                new MockHttpServletResponse(),
                new MockFilterChain());

        var authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertEquals("admin", authentication.getName());
        assertEquals("ROLE_ADMIN", authentication.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void doesNotBypassAuthenticationOutsideDevProfile() throws Exception {
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(
                mock(JwtService.class),
                mock(AppUserRepository.class),
                environment("prod"),
                true,
                "admin");

        filter.doFilter(
                apiRequest(),
                new MockHttpServletResponse(),
                new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void doesNotBypassAuthenticationWhenTheOptInFlagIsDisabled() throws Exception {
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(
                mock(JwtService.class),
                mock(AppUserRepository.class),
                environment("dev"),
                false,
                "admin");

        filter.doFilter(
                apiRequest(),
                new MockHttpServletResponse(),
                new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void doesNotBypassAuthenticationForNonAdminUsers() throws Exception {
        AppUserRepository users = mock(AppUserRepository.class);
        AppUser storeKeeper = new AppUser(
                "admin", "admin@localhost", "encoded", "Local Admin", UserRole.STORE_KEEPER);
        when(users.findByUsernameIgnoreCase("admin")).thenReturn(Optional.of(storeKeeper));
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(
                mock(JwtService.class),
                users,
                environment("dev"),
                true,
                "admin");

        filter.doFilter(
                apiRequest(),
                new MockHttpServletResponse(),
                new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    private MockHttpServletRequest apiRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/users/me");
        return request;
    }

    private MockEnvironment environment(String profile) {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles(profile);
        return environment;
    }
}
