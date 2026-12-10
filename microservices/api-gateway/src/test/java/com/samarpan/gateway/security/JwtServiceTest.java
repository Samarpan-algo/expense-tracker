package com.samarpan.gateway.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    static final String SECRET = "test-secret-that-is-at-least-32-characters-long";

    private final JwtService jwtService = new JwtService(SECRET);

    @Test
    void validTokenGivesUserId() {
        String token = TestTokens.create(SECRET, 7L, 15);

        assertThat(jwtService.extractUserId(token)).isEqualTo(7L);
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        String foreignToken = TestTokens.create("another-secret-that-is-also-32-characters-long", 7L, 15);

        assertThatThrownBy(() -> jwtService.extractUserId(foreignToken))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void expiredTokenThrowsExpiredJwtException() {
        String token = TestTokens.create(SECRET, 7L, -1); // expiry 1 minute in the past

        assertThatThrownBy(() -> jwtService.extractUserId(token))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void shortSecretFailsAtStartup() {
        assertThatThrownBy(() -> new JwtService("too-short"))
                .isInstanceOf(IllegalStateException.class);
    }
}
