package com.example.usermanagement.service.impl;

import com.example.usermanagement.dto.request.AuthRequestDto;
import com.example.usermanagement.dto.request.RefreshTokenRequestDto;
import com.example.usermanagement.dto.request.UserRequestDto;
import com.example.usermanagement.dto.response.AuthResponseDto;
import com.example.usermanagement.dto.response.UserResponseDto;
import com.example.usermanagement.entity.RefreshToken;
import com.example.usermanagement.entity.User;
import com.example.usermanagement.exception.InvalidTokenException;
import com.example.usermanagement.exception.ResourceNotFoundException;
import com.example.usermanagement.mapper.UserMapper;
import com.example.usermanagement.repository.UserRepository;
import com.example.usermanagement.security.JwtService;
import com.example.usermanagement.service.AuthService;
import com.example.usermanagement.service.RefreshTokenService;
import com.example.usermanagement.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Default implementation of {@link AuthService} handling registration, JWT login,
 * refresh token rotation, and logout revocation.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserService userService;
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    @Override
    @Transactional
    public AuthResponseDto register(UserRequestDto requestDto) {
        UserResponseDto createdUser = userService.createUser(requestDto);
        User user = userRepository.findById(createdUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", createdUser.getId()));

        UserDetails userDetails = buildUserDetails(user.getEmail());
        String accessToken = generateAccessToken(user, userDetails);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user);

        log.info("Issued access and refresh tokens upon registration for email={}", createdUser.getEmail());
        return buildAuthResponse(accessToken, refreshToken.getToken(), createdUser);
    }

    @Override
    @Transactional
    public AuthResponseDto login(AuthRequestDto requestDto) {
        String normalizedEmail = requestDto.getEmail().trim().toLowerCase(Locale.ROOT);

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, requestDto.getPassword())
        );

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", normalizedEmail));

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        UserResponseDto userDto = userMapper.toResponseDto(user);

        String accessToken = generateAccessToken(user, userDetails);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user);

        log.info("User authenticated successfully: email={}", normalizedEmail);
        return buildAuthResponse(accessToken, refreshToken.getToken(), userDto);
    }

    @Override
    @Transactional(noRollbackFor = InvalidTokenException.class)
    public AuthResponseDto refreshToken(RefreshTokenRequestDto requestDto) {
        RefreshToken rotatedToken = refreshTokenService.rotateRefreshToken(requestDto.getRefreshToken());
        User user = rotatedToken.getUser();

        UserDetails userDetails = buildUserDetails(user.getEmail());
        UserResponseDto userDto = userMapper.toResponseDto(user);
        String newAccessToken = generateAccessToken(user, userDetails);

        log.info("Rotated refresh token and issued new access token for userId={}", user.getId());
        return buildAuthResponse(newAccessToken, rotatedToken.getToken(), userDto);
    }

    @Override
    @Transactional
    public void logout(RefreshTokenRequestDto requestDto) {
        refreshTokenService.revokeRefreshToken(requestDto.getRefreshToken());
    }

    private String generateAccessToken(User user, UserDetails userDetails) {
        return jwtService.generateToken(
                Map.of("userId", user.getId(), "name", user.getName()),
                userDetails
        );
    }

    private UserDetails buildUserDetails(String email) {
        return new org.springframework.security.core.userdetails.User(
                email,
                "",
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }

    private AuthResponseDto buildAuthResponse(String accessToken, String refreshToken, UserResponseDto userDto) {
        return AuthResponseDto.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtService.getExpirationMs() / 1000)
                .refreshExpiresIn(refreshTokenService.getRefreshTokenExpirationMs() / 1000)
                .user(userDto)
                .build();
    }
}
