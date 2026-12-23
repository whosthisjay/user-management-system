package com.example.usermanagement.service;

import com.example.usermanagement.entity.RefreshToken;
import com.example.usermanagement.entity.User;

/**
 * Service contract for issuing, rotating, and revoking persistent refresh tokens.
 */
public interface RefreshTokenService {

    RefreshToken createRefreshToken(User user);

    RefreshToken rotateRefreshToken(String token);

    void revokeRefreshToken(String token);

    long getRefreshTokenExpirationMs();
}
