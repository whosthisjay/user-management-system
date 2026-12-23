package com.example.usermanagement.service;

import com.example.usermanagement.dto.request.AuthRequestDto;
import com.example.usermanagement.dto.request.RefreshTokenRequestDto;
import com.example.usermanagement.dto.request.UserRequestDto;
import com.example.usermanagement.dto.response.AuthResponseDto;

/**
 * Service contract for user registration, JWT login, token refresh, and logout.
 */
public interface AuthService {

    AuthResponseDto register(UserRequestDto requestDto);

    AuthResponseDto login(AuthRequestDto requestDto);

    AuthResponseDto refreshToken(RefreshTokenRequestDto requestDto);

    void logout(RefreshTokenRequestDto requestDto);
}
