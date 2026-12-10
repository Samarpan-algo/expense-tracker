package com.samarpan.authservice.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;

/**
 * Creates access tokens (JWT, signed with HS256).
 * This service only CREATES tokens. The api-gateway CHECKS them, using the same JWT_SECRET.
 * The token carries a "userId" claim, so the gateway can pass the user's id to the other services.
 */
@Service
public class JwtService {

    private final SecretKey signingKey;
    private final Duration accessTokenValidity;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.access-token-minutes}") long accessTokenMinutes) {
        // HS256 needs a key of at least 256 bits = 32 bytes. Fail fast at startup otherwise.
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET must be set and at least 32 characters long");
        }
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenValidity = Duration.ofMinutes(accessTokenMinutes);
    }

    public String generateToken(String username, Long userId) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(username)
                .claim("userId", userId)
                .issuedAt(new Date(now))
                .expiration(new Date(now + accessTokenValidity.toMillis()))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }
}
