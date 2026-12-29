package com.a3soft.backend.security;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String TEST_SECRET = Base64.getEncoder()
            .encodeToString("unit-test-secret-key-at-least-32-bytes!".getBytes());

    @Test
    void generateAndValidateTokenSucceeds() {
        JwtService jwtService = new JwtService(TEST_SECRET, 60_000L);
        UserDetails user = new User("john@example.com", "hashed", List.of(new SimpleGrantedAuthority("ROLE_USER")));

        String token = jwtService.generateToken(user, "ROLE_USER");

        assertEquals("john@example.com", jwtService.extractUsername(token));
        assertTrue(jwtService.isTokenValid(token, user));
        assertEquals(60L, jwtService.getExpirationSeconds());
    }

    @Test
    void shortSecretThrowsIllegalStateException() {
        String shortSecret = Base64.getEncoder().encodeToString("too-short".getBytes());
        assertThrows(IllegalStateException.class, () -> new JwtService(shortSecret, 60_000L));
    }

    @Test
    void tokenInvalidForDifferentUser() {
        JwtService jwtService = new JwtService(TEST_SECRET, 60_000L);
        UserDetails alice = new User("alice@example.com", "hashed", List.of(new SimpleGrantedAuthority("ROLE_USER")));
        UserDetails bob = new User("bob@example.com", "hashed", List.of(new SimpleGrantedAuthority("ROLE_USER")));

        String token = jwtService.generateToken(alice, "ROLE_USER");

        assertFalse(jwtService.isTokenValid(token, bob));
    }

    @Test
    void tamperedTokenThrowsJwtException() {
        JwtService jwtService = new JwtService(TEST_SECRET, 60_000L);
        UserDetails user = new User("john@example.com", "hashed", List.of(new SimpleGrantedAuthority("ROLE_USER")));

        String token = jwtService.generateToken(user, "ROLE_USER") + "tampered";

        assertThrows(JwtException.class, () -> jwtService.extractUsername(token));
    }
}
