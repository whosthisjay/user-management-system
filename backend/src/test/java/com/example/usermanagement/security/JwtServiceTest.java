package com.example.usermanagement.security;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String TEST_SECRET =
            "dXNlci1tYW5hZ2VtZW50LXNlcnZpY2UtZW50ZXJwcmlzZS1qd3Qtc2VjcmV0LWtleS0yMDI2LTI1NmJpdCE=";

    private JwtService jwtService;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(TEST_SECRET, 3_600_000L);
        userDetails = new User(
                "aarav.sharma@example.com",
                "encoded-password",
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }

    @Test
    @DisplayName("generateToken embeds subject and custom claims and validates against UserDetails")
    void generateAndValidateToken_Success() {
        String token = jwtService.generateToken(
                Map.of("userId", 1L, "name", "Aarav Sharma"),
                userDetails
        );

        assertThat(token).isNotBlank();
        assertThat(jwtService.extractUsername(token)).isEqualTo("aarav.sharma@example.com");
        assertThat(jwtService.isTokenValid(token, userDetails)).isTrue();
    }

    @Test
    @DisplayName("isTokenValid returns false when token username does not match UserDetails")
    void isTokenValid_WrongUser() {
        String token = jwtService.generateToken(userDetails);
        UserDetails otherUser = new User(
                "other@example.com",
                "encoded-password",
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );

        assertThat(jwtService.isTokenValid(token, otherUser)).isFalse();
    }

    @Test
    @DisplayName("extractUsername throws JwtException for tampered token")
    void extractUsername_TamperedToken() {
        String token = jwtService.generateToken(userDetails) + "tampered";

        assertThatThrownBy(() -> jwtService.extractUsername(token))
                .isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("expired token is rejected with JwtException")
    void expiredToken_ThrowsJwtException() {
        JwtService expiredJwtService = new JwtService(TEST_SECRET, -1_000L);
        String expiredToken = expiredJwtService.generateToken(userDetails);

        assertThatThrownBy(() -> jwtService.isTokenValid(expiredToken, userDetails))
                .isInstanceOf(JwtException.class);
    }
}
