package com.example.usermanagement.service;

import com.example.usermanagement.entity.RefreshToken;
import com.example.usermanagement.entity.User;
import com.example.usermanagement.exception.InvalidTokenException;
import com.example.usermanagement.repository.RefreshTokenRepository;
import com.example.usermanagement.service.impl.RefreshTokenServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceImplTest {

    private static final long REFRESH_EXPIRATION_MS = 604_800_000L;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    private RefreshTokenServiceImpl refreshTokenService;
    private User user;

    @BeforeEach
    void setUp() {
        refreshTokenService = new RefreshTokenServiceImpl(refreshTokenRepository, REFRESH_EXPIRATION_MS);
        user = User.builder()
                .id(1L)
                .name("Aarav Sharma")
                .email("aarav.sharma@example.com")
                .build();
    }

    @Test
    @DisplayName("createRefreshToken persists non-revoked token with future expiration")
    void createRefreshToken_Success() {
        when(refreshTokenRepository.save(any(RefreshToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RefreshToken created = refreshTokenService.createRefreshToken(user);

        assertThat(created.getToken()).isNotBlank();
        assertThat(created.isRevoked()).isFalse();
        assertThat(created.getExpiresAt()).isAfter(Instant.now());
        assertThat(created.getUser()).isEqualTo(user);
    }

    @Test
    @DisplayName("rotateRefreshToken revokes old token and issues a new token")
    void rotateRefreshToken_Success() {
        RefreshToken existing = RefreshToken.builder()
                .id(10L)
                .token("old-token")
                .user(user)
                .expiresAt(Instant.now().plusSeconds(3600))
                .revoked(false)
                .build();

        when(refreshTokenRepository.findByToken("old-token")).thenReturn(Optional.of(existing));
        when(refreshTokenRepository.save(any(RefreshToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RefreshToken rotated = refreshTokenService.rotateRefreshToken("old-token");

        assertThat(existing.isRevoked()).isTrue();
        assertThat(rotated.getToken()).isNotBlank().isNotEqualTo("old-token");
        assertThat(rotated.isRevoked()).isFalse();
    }

    @Test
    @DisplayName("rotateRefreshToken revokes all active user tokens when a revoked token is reused")
    void rotateRefreshToken_ReuseDetection() {
        RefreshToken revokedToken = RefreshToken.builder()
                .id(10L)
                .token("reused-token")
                .user(user)
                .expiresAt(Instant.now().plusSeconds(3600))
                .revoked(true)
                .build();

        when(refreshTokenRepository.findByToken("reused-token")).thenReturn(Optional.of(revokedToken));
        when(refreshTokenRepository.revokeAllActiveTokensByUserId(1L)).thenReturn(1);

        assertThatThrownBy(() -> refreshTokenService.rotateRefreshToken("reused-token"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("revoked");

        verify(refreshTokenRepository).revokeAllActiveTokensByUserId(1L);
    }

    @Test
    @DisplayName("rotateRefreshToken throws InvalidTokenException when token is expired")
    void rotateRefreshToken_Expired() {
        RefreshToken expired = RefreshToken.builder()
                .id(10L)
                .token("expired-token")
                .user(user)
                .expiresAt(Instant.now().minusSeconds(60))
                .revoked(false)
                .build();

        when(refreshTokenRepository.findByToken("expired-token")).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> refreshTokenService.rotateRefreshToken("expired-token"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("expired");

        assertThat(expired.isRevoked()).isTrue();
        verify(refreshTokenRepository).save(expired);
    }

    @Test
    @DisplayName("revokeRefreshToken marks active token as revoked")
    void revokeRefreshToken_Success() {
        RefreshToken active = RefreshToken.builder()
                .id(10L)
                .token("active-token")
                .user(user)
                .expiresAt(Instant.now().plusSeconds(3600))
                .revoked(false)
                .build();

        when(refreshTokenRepository.findByToken("active-token")).thenReturn(Optional.of(active));

        refreshTokenService.revokeRefreshToken("active-token");

        assertThat(active.isRevoked()).isTrue();
        verify(refreshTokenRepository).save(active);
    }
}
