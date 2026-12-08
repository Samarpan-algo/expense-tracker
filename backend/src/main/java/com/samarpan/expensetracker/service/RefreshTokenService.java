package com.samarpan.expensetracker.service;

import com.samarpan.expensetracker.entity.RefreshToken;
import com.samarpan.expensetracker.entity.User;
import com.samarpan.expensetracker.exception.InvalidTokenException;
import com.samarpan.expensetracker.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Refresh tokens are random UUIDs stored in the DB (so they can be revoked on logout),
 * valid for 7 days. Each user has at most one; a new one always replaces the old one.
 */
@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final Duration validity;

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository,
                               @Value("${app.refresh-token.days}") long validityDays) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.validity = Duration.ofDays(validityDays);
    }

    /** Used on signup/login: reuse the user's row if it exists, with a fresh token value. */
    @Transactional
    public RefreshToken createOrReplace(User user) {
        RefreshToken refreshToken = refreshTokenRepository.findByUser(user).orElseGet(() -> {
            RefreshToken fresh = new RefreshToken();
            fresh.setUser(user);
            return fresh;
        });
        return renew(refreshToken);
    }

    /**
     * Used on /refresh: check the token, then replace it (rotation).
     * The old value stops working immediately, so a stolen old token is useless.
     */
    @Transactional
    public RefreshToken verifyAndRotate(String token) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> new InvalidTokenException("Invalid refresh token"));
        if (refreshToken.isExpired()) {
            throw new InvalidTokenException("Refresh token expired, please log in again");
        }
        return renew(refreshToken);
    }

    /** Used on logout. Unknown token = already logged out, so no error. */
    @Transactional
    public void delete(String token) {
        refreshTokenRepository.findByToken(token).ifPresent(refreshTokenRepository::delete);
    }

    private RefreshToken renew(RefreshToken refreshToken) {
        refreshToken.setToken(UUID.randomUUID().toString());
        refreshToken.setExpiryDate(Instant.now().plus(validity));
        return refreshTokenRepository.save(refreshToken);
    }
}
