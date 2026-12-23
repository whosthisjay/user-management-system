package com.example.usermanagement.controller;

import com.example.usermanagement.config.SecurityConfig;
import com.example.usermanagement.dto.request.AuthRequestDto;
import com.example.usermanagement.dto.request.RefreshTokenRequestDto;
import com.example.usermanagement.dto.request.UserRequestDto;
import com.example.usermanagement.dto.response.AuthResponseDto;
import com.example.usermanagement.dto.response.UserResponseDto;
import com.example.usermanagement.enums.Gender;
import com.example.usermanagement.exception.DuplicateResourceException;
import com.example.usermanagement.exception.GlobalExceptionHandler;
import com.example.usermanagement.exception.InvalidTokenException;
import com.example.usermanagement.security.JwtAuthenticationEntryPoint;
import com.example.usermanagement.security.JwtAuthenticationFilter;
import com.example.usermanagement.security.JwtService;
import com.example.usermanagement.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtAuthenticationEntryPoint.class,
        GlobalExceptionHandler.class
})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    private UserRequestDto registerRequest;
    private AuthResponseDto authResponse;

    @BeforeEach
    void setUp() {
        registerRequest = UserRequestDto.builder()
                .name("Aarav Sharma")
                .age(28)
                .address("221B Baker Street, Bengaluru")
                .mobileNumber("9876543210")
                .email("aarav.sharma@example.com")
                .password("Secure@123")
                .gender(Gender.MALE)
                .hobbies(List.of("Reading", "Cycling"))
                .build();

        UserResponseDto userDto = UserResponseDto.builder()
                .id(1L)
                .name("Aarav Sharma")
                .age(28)
                .address("221B Baker Street, Bengaluru")
                .mobileNumber("9876543210")
                .email("aarav.sharma@example.com")
                .gender(Gender.MALE)
                .hobbies(List.of("Reading", "Cycling"))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        authResponse = AuthResponseDto.builder()
                .accessToken("mock.jwt.token")
                .refreshToken("mock-refresh-token")
                .tokenType("Bearer")
                .expiresIn(900)
                .refreshExpiresIn(604800)
                .user(userDto)
                .build();
    }

    @Test
    @DisplayName("POST /api/v1/auth/register returns 201 Created with access and refresh tokens")
    void register_ReturnsCreatedWithTokens() throws Exception {
        when(authService.register(any(UserRequestDto.class))).thenReturn(authResponse);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/users/1")))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").value("mock.jwt.token"))
                .andExpect(jsonPath("$.data.refreshToken").value("mock-refresh-token"))
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.expiresIn").value(900))
                .andExpect(jsonPath("$.data.refreshExpiresIn").value(604800))
                .andExpect(jsonPath("$.data.user.email").value("aarav.sharma@example.com"))
                .andExpect(jsonPath("$.data.user.password").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/v1/auth/register returns 409 Conflict when email already exists")
    void register_DuplicateEmail() throws Exception {
        when(authService.register(any(UserRequestDto.class)))
                .thenThrow(new DuplicateResourceException("User", "email", "aarav.sharma@example.com"));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("DUPLICATE_RESOURCE"));
    }

    @Test
    @DisplayName("POST /api/v1/auth/login returns 200 OK with access and refresh tokens")
    void login_ReturnsOkWithTokens() throws Exception {
        AuthRequestDto loginRequest = AuthRequestDto.builder()
                .email("aarav.sharma@example.com")
                .password("Secure@123")
                .build();

        when(authService.login(any(AuthRequestDto.class))).thenReturn(authResponse);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Login successful"))
                .andExpect(jsonPath("$.data.accessToken").value("mock.jwt.token"))
                .andExpect(jsonPath("$.data.refreshToken").value("mock-refresh-token"))
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"));
    }

    @Test
    @DisplayName("POST /api/v1/auth/login returns 401 Unauthorized on bad credentials")
    void login_BadCredentials_ReturnsUnauthorized() throws Exception {
        AuthRequestDto loginRequest = AuthRequestDto.builder()
                .email("aarav.sharma@example.com")
                .password("Wrong@123")
                .build();

        when(authService.login(any(AuthRequestDto.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.errorCode").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    @DisplayName("POST /api/v1/auth/refresh returns 200 OK with rotated tokens")
    void refresh_ReturnsOkWithNewTokens() throws Exception {
        RefreshTokenRequestDto refreshRequest = RefreshTokenRequestDto.builder()
                .refreshToken("old-refresh-token")
                .build();

        when(authService.refreshToken(any(RefreshTokenRequestDto.class))).thenReturn(authResponse);

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(refreshRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Token refreshed successfully"))
                .andExpect(jsonPath("$.data.accessToken").value("mock.jwt.token"))
                .andExpect(jsonPath("$.data.refreshToken").value("mock-refresh-token"));
    }

    @Test
    @DisplayName("POST /api/v1/auth/refresh returns 401 Unauthorized for invalid or expired refresh token")
    void refresh_InvalidToken_ReturnsUnauthorized() throws Exception {
        RefreshTokenRequestDto refreshRequest = RefreshTokenRequestDto.builder()
                .refreshToken("invalid-token")
                .build();

        when(authService.refreshToken(any(RefreshTokenRequestDto.class)))
                .thenThrow(new InvalidTokenException("Invalid refresh token"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(refreshRequest)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.errorCode").value("INVALID_REFRESH_TOKEN"));
    }

    @Test
    @DisplayName("POST /api/v1/auth/logout returns 200 OK and revokes refresh token")
    void logout_ReturnsOk() throws Exception {
        RefreshTokenRequestDto logoutRequest = RefreshTokenRequestDto.builder()
                .refreshToken("mock-refresh-token")
                .build();

        doNothing().when(authService).logout(any(RefreshTokenRequestDto.class));

        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(logoutRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Logged out successfully"))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    @Test
    @DisplayName("POST /api/v1/auth/logout returns 401 Unauthorized when refresh token does not exist")
    void logout_InvalidToken_ReturnsUnauthorized() throws Exception {
        RefreshTokenRequestDto logoutRequest = RefreshTokenRequestDto.builder()
                .refreshToken("unknown-token")
                .build();

        doThrow(new InvalidTokenException("Invalid refresh token"))
                .when(authService).logout(any(RefreshTokenRequestDto.class));

        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(logoutRequest)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REFRESH_TOKEN"));
    }
}
