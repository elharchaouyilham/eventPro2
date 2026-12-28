package com.example.eventPro2.security;

import com.example.eventPro2.enums.UserRole;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String SECRET = "test-only-fictional-secret-change-me-0123456789abcdef";

    private JwtService jwtService() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret(SECRET);
        return new JwtService(properties);
    }

    @Test
    void accessTokenContientEmailEtRole() {
        JwtService service = jwtService();

        String token = service.generateAccessToken("client@example.com", UserRole.CLIENT);

        assertNotNull(token);
        assertTrue(service.isTokenValid(token));
        assertTrue(service.isAccessToken(token));
        assertEquals("client@example.com", service.extractEmail(token));
        assertEquals(UserRole.CLIENT, service.extractRole(token));
    }

    @Test
    void refreshTokenEstDeTypeRefreshSansRole() {
        JwtService service = jwtService();

        String token = service.generateRefreshToken("client@example.com");

        assertTrue(service.isTokenValid(token));
        assertTrue(service.isRefreshToken(token));
        assertFalse(service.isAccessToken(token));
        assertEquals("client@example.com", service.extractEmail(token));
        assertNull(service.extractRole(token));
    }

    @Test
    void tokenMalformeEstInvalide() {
        JwtService service = jwtService();

        assertFalse(service.isTokenValid("not-a-jwt"));
        assertThrows(RuntimeException.class, () -> service.extractEmail("not-a-jwt"));
    }

    @Test
    void tokenModifieEstInvalide() {
        JwtService service = jwtService();
        String token = service.generateAccessToken("client@example.com", UserRole.CLIENT);
        char last = token.charAt(token.length() - 1);
        String tampered = token.substring(0, token.length() - 1) + (last == 'a' ? 'b' : 'a');

        assertFalse(service.isTokenValid(tampered));
    }

    @Test
    void tokenExpireEstInvalide() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret(SECRET);
        properties.setAccessTokenExpirationMs(-1_000);
        JwtService service = new JwtService(properties);

        String token = service.generateAccessToken("client@example.com", UserRole.CLIENT);

        assertFalse(service.isTokenValid(token));
    }

    @Test
    void tokenSigneAvecUnAutreSecretEstInvalide() {
        JwtService issuer = jwtService();
        JwtProperties otherProperties = new JwtProperties();
        otherProperties.setSecret("other-fictional-secret-change-me-0123456789abcdef");
        JwtService verifier = new JwtService(otherProperties);

        String token = issuer.generateAccessToken("client@example.com", UserRole.CLIENT);

        assertFalse(verifier.isTokenValid(token));
    }
}
