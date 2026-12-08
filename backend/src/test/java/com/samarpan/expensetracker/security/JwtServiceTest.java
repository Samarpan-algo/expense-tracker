package com.samarpan.expensetracker.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "test-secret-that-is-at-least-32-characters-long";

    private final JwtService jwtService = new JwtService(SECRET, 15);

    @Test
    void generatedTokenContainsUsernameAndIsValid() {
        String token = jwtService.generateToken("alice");
        UserDetails alice = User.withUsername("alice").password("x").roles("USER").build();

        assertThat(jwtService.extractUsername(token)).isEqualTo("alice");
        assertThat(jwtService.isTokenValid(token, alice)).isTrue();
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        JwtService other = new JwtService("another-secret-that-is-also-32-characters-long", 15);
        String foreignToken = other.generateToken("alice");

        assertThatThrownBy(() -> jwtService.extractUsername(foreignToken))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void expiredTokenThrowsExpiredJwtException() {
        JwtService alreadyExpired = new JwtService(SECRET, -1); // expiry 1 minute in the past
        String token = alreadyExpired.generateToken("alice");

        assertThatThrownBy(() -> jwtService.extractUsername(token))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void shortSecretFailsAtStartup() {
        assertThatThrownBy(() -> new JwtService("too-short", 15))
                .isInstanceOf(IllegalStateException.class);
    }
}
