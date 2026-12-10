package com.samarpan.gateway.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import java.nio.charset.StandardCharsets;
import java.util.Date;

/** Builds tokens the same way auth-service does, for the tests. */
final class TestTokens {

    private TestTokens() {
    }

    static String create(String secret, Long userId, long minutesValid) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject("alice")
                .claim("userId", userId)
                .issuedAt(new Date(now))
                .expiration(new Date(now + minutesValid * 60_000))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)), Jwts.SIG.HS256)
                .compact();
    }
}
