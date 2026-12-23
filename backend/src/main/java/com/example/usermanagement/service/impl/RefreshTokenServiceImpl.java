package com.example.usermanagement.service.impl;

import com.example.usermanagement.entity.RefreshToken;
import com.example.usermanagement.entity.User;
import com.example.usermanagement.exception.InvalidTokenException;
import com.example.usermanagement.repository.RefreshTokenRepository;
import com.example.usermanagement.service.RefreshTokenService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

/**
 * Default implementation of {@link RefreshTokenService} supporting secure token generation,
 * expiry verification, rotation with reuse detection, and logout revocation.
 */
@Slf4j
@Service
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private static final int TOKEN_BYTE_LENGTH = 48;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final RefreshTokenRepository refreshTokenRepository;
    private final long refreshTokenExpirationMs;

    public RefreshTokenServiceImpl(
            RefreshTokenRepository refreshTokenRepository,
            @Value("${app.jwt.refresh-token-expiration-ms}") long refreshTokenExpirationMs
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshTokenExpirationMs = refreshTokenExpirationMs;
    }

    @Override
    @Transactional
    public RefreshToken createRefreshToken(User user) {
        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .token(generateSecureToken())
                .expiresAt(Instant.now().plusMillis(refreshTokenExpirationMs))
                .revoked(false)
                .createdAt(Instant.now())
                .build();

        return refreshTokenRepository.save(refreshToken);
    }

    @Override
    @Transactional(noRollbackFor = InvalidTokenException.class)
    public RefreshToken rotateRefreshToken(String token) {
        RefreshToken existingToken = refreshTokenRepository.findByToken(token.trim())
                .orElseThrow(() -> new InvalidTokenException("Invalid refresh token"));

        if (existingToken.isRevoked()) {
            // Reuse of a rotated/revoked token indicates potential compromise: revoke all user tokens.
            int revokedCount = refreshTokenRepository.revokeAllActiveTokensByUserId(existingToken.getUser().getId());
            log.warn("Detected reuse of revoked refresh token for userId={}; revoked {} active tokens",
                    existingToken.getUser().getId(), revokedCount);
            throw new InvalidTokenException("Refresh token has been revoked. Please log in again.");
        }

        if (existingToken.getExpiresAt().isBefore(Instant.now())) {
            existingToken.setRevoked(true);
            refreshTokenRepository.save(existingToken);
            throw new InvalidTokenException("Refresh token has expired. Please log in again.");
        }

        existingToken.setRevoked(true);
        refreshTokenRepository.save(existingToken);

        return createRefreshToken(existingToken.getUser());
    }

    @Override
    @Transactional
    public void revokeRefreshToken(String token) {
        RefreshToken existingToken = refreshTokenRepository.findByToken(token.trim())
                .orElseThrow(() -> new InvalidTokenException("Invalid refresh token"));

        if (!existingToken.isRevoked()) {
            existingToken.setRevoked(true);
            refreshTokenRepository.save(existingToken);
            log.info("Revoked refresh token for userId={}", existingToken.getUser().getId());
        }
    }

    @Override
    public long getRefreshTokenExpirationMs() {
        return refreshTokenExpirationMs;
    }

    private String generateSecureToken() {
        byte[] randomBytes = new byte[TOKEN_BYTE_LENGTH];
        SECURE_RANDOM.nextBytes(randomBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }
}
