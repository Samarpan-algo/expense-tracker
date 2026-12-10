package com.samarpan.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

/**
 * Checks access tokens (JWT, HS256) created by auth-service. Both use the same JWT_SECRET.
 */
@Service
public class JwtService {

    private final SecretKey signingKey;

    public JwtService(@Value("${app.jwt.secret}") String secret) {
        // HS256 needs a key of at least 256 bits = 32 bytes. Fail fast at startup otherwise.
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET must be set and at least 32 characters long");
        }
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Returns the "userId" claim of a valid token.
     * Throws a JwtException if the signature is wrong, the token is malformed or it has expired
     * (ExpiredJwtException is a subclass of JwtException).
     */
    public Long extractUserId(String token) throws JwtException {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        Long userId = claims.get("userId", Long.class);
        if (userId == null) {
            throw new JwtException("Token has no userId claim");
        }
        return userId;
    }
}
