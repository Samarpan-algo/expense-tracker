package com.samarpan.expensetracker.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;

/**
 * Creates and checks access tokens (JWT, signed with HS256).
 * Reworked from the old authservice JwtService: the secret now comes from JWT_SECRET
 * instead of being hardcoded, and the lifetime is 15 minutes.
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

    public String generateToken(String username) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(username)
                .issuedAt(new Date(now))
                .expiration(new Date(now + accessTokenValidity.toMillis()))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Returns the username stored in the token.
     * Throws a JwtException if the signature is wrong, the token is malformed or it has expired
     * (ExpiredJwtException is a subclass of JwtException).
     */
    public String extractUsername(String token) throws JwtException {
        return parseClaims(token).getSubject();
    }

    public boolean isTokenValid(String token, UserDetails userDetails) {
        Claims claims = parseClaims(token); // also checks signature and expiry
        return claims.getSubject().equals(userDetails.getUsername());
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
