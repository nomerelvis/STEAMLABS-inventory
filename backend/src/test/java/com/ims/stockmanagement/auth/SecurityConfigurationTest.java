package com.ims.stockmanagement.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

class SecurityConfigurationTest {
    @Test
    void allowsOnlyConfiguredOriginsWithCredentialsForApiRequests() {
        SecurityConfiguration configuration = configuration(
                " http://localhost:5173, http://127.0.0.1:5173 ");
        CorsConfigurationSource source = configuration.corsConfigurationSource();
        CorsConfiguration cors = source.getCorsConfiguration(
                new MockHttpServletRequest("OPTIONS", "/api/v1/auth/login"));

        assertNotNull(cors);
        assertEquals(
                List.of("http://localhost:5173", "http://127.0.0.1:5173"),
                cors.getAllowedOrigins());
        assertEquals("http://localhost:5173", cors.checkOrigin("http://localhost:5173"));
        assertEquals("http://127.0.0.1:5173", cors.checkOrigin("http://127.0.0.1:5173"));
        assertNull(cors.checkOrigin("http://localhost:5174"));
        assertTrue(cors.getAllowCredentials());
        assertTrue(cors.getAllowedMethods().contains("POST"));
        assertTrue(cors.getAllowedHeaders().containsAll(Arrays.asList(
                "Authorization", "Content-Type", "Accept")));
        assertFalse(cors.getAllowedOrigins().contains("*"));
    }

    @Test
    void rejectsWildcardOriginsWhenCredentialsAreEnabled() {
        assertThrows(IllegalArgumentException.class, () -> configuration("*"));
    }

    private SecurityConfiguration configuration(String origins) {
        return new SecurityConfiguration(mock(JwtAuthenticationFilter.class), origins, new ObjectMapper());
    }
}
