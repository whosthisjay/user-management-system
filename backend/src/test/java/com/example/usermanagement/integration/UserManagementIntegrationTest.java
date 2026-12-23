package com.example.usermanagement.integration;

import com.example.usermanagement.dto.request.AuthRequestDto;
import com.example.usermanagement.dto.request.RefreshTokenRequestDto;
import com.example.usermanagement.dto.request.UserPatchRequestDto;
import com.example.usermanagement.dto.request.UserRequestDto;
import com.example.usermanagement.entity.User;
import com.example.usermanagement.enums.Gender;
import com.example.usermanagement.repository.RefreshTokenRepository;
import com.example.usermanagement.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanDatabase() {
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Full access + refresh token rotation, logout revocation, reuse detection, and CRUD lifecycle")
    void fullAccessRefreshAndCrudLifecycle() throws Exception {
        // 0. Protected endpoints reject unauthenticated requests
        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("UNAUTHORIZED"));

        UserRequestDto registerDto = UserRequestDto.builder()
                .name("Priya Nair")
                .age(26)
                .address("14 Indiranagar, Bengaluru")
                .mobileNumber("9812345678")
                .email("Priya.Nair@Example.com")
                .password("Strong@2025")
                .gender(Gender.FEMALE)
                .hobbies(List.of("Swimming", "Cooking"))
                .build();

        // 1. Register user -> issues accessToken and refreshToken
        MvcResult registerResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerDto)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.user.email").value("priya.nair@example.com"))
                .andExpect(jsonPath("$.data.user.password").doesNotExist())
                .andReturn();

        JsonNode registerJson = objectMapper.readTree(registerResult.getResponse().getContentAsString());
        long userId = registerJson.get("data").get("user").get("id").asLong();

        // Verify password was BCrypt-hashed in DB
        User persistedUser = userRepository.findById(userId).orElseThrow();
        assertThat(persistedUser.getPassword()).isNotEqualTo("Strong@2025");
        assertThat(passwordEncoder.matches("Strong@2025", persistedUser.getPassword())).isTrue();

        // 2. Duplicate registration check
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerDto)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("DUPLICATE_RESOURCE"));

        // 3. Invalid password login check
        AuthRequestDto invalidLogin = AuthRequestDto.builder()
                .email("priya.nair@example.com")
                .password("Wrong@2025")
                .build();

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidLogin)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_CREDENTIALS"));

        // 4. Valid login -> obtain accessToken & refreshToken
        AuthRequestDto validLogin = AuthRequestDto.builder()
                .email("priya.nair@example.com")
                .password("Strong@2025")
                .build();

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validLogin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andReturn();

        JsonNode loginData = objectMapper.readTree(loginResult.getResponse().getContentAsString()).get("data");
        String initialRefreshToken = loginData.get("refreshToken").asText();

        // 5. Refresh token rotation -> issues new accessToken & rotated refreshToken
        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                RefreshTokenRequestDto.builder().refreshToken(initialRefreshToken).build()
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andReturn();

        JsonNode refreshedData = objectMapper.readTree(refreshResult.getResponse().getContentAsString()).get("data");
        String rotatedRefreshToken = refreshedData.get("refreshToken").asText();
        String accessToken = refreshedData.get("accessToken").asText();
        assertThat(rotatedRefreshToken).isNotEqualTo(initialRefreshToken);

        // 6. Reuse of already-rotated refresh token is rejected and revokes active tokens
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                RefreshTokenRequestDto.builder().refreshToken(initialRefreshToken).build()
                        )))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REFRESH_TOKEN"));

        // Confirm the rotated token was also revoked due to reuse detection
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                RefreshTokenRequestDto.builder().refreshToken(rotatedRefreshToken).build()
                        )))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REFRESH_TOKEN"));

        // 7. Re-login and perform protected CRUD operations
        MvcResult secondLoginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validLogin)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode secondLoginData = objectMapper.readTree(secondLoginResult.getResponse().getContentAsString()).get("data");
        String authHeader = "Bearer " + secondLoginData.get("accessToken").asText();
        String activeRefreshToken = secondLoginData.get("refreshToken").asText();

        // Logout revokes the refresh token
        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                RefreshTokenRequestDto.builder().refreshToken(activeRefreshToken).build()
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logged out successfully"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                RefreshTokenRequestDto.builder().refreshToken(activeRefreshToken).build()
                        )))
                .andExpect(status().isUnauthorized());

        // Get user by ID with accessToken
        mockMvc.perform(get("/api/v1/users/{id}", userId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Priya Nair"));

        // Partial update (PATCH)
        UserPatchRequestDto patchDto = UserPatchRequestDto.builder()
                .age(27)
                .hobbies(List.of("Running", "Chess"))
                .build();

        mockMvc.perform(patch("/api/v1/users/{id}", userId)
                        .header(HttpHeaders.AUTHORIZATION, authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(patchDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.age").value(27))
                .andExpect(jsonPath("$.data.hobbies[1]").value("Chess"));

        // Full update (PUT)
        UserRequestDto updateDto = UserRequestDto.builder()
                .name("Priya Menon")
                .age(28)
                .address("99 Marine Drive, Mumbai")
                .mobileNumber("9812345678")
                .email("priya.menon@example.com")
                .password("Updated@2025")
                .gender(Gender.FEMALE)
                .hobbies(List.of("Trekking"))
                .build();

        mockMvc.perform(put("/api/v1/users/{id}", userId)
                        .header(HttpHeaders.AUTHORIZATION, authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Priya Menon"))
                .andExpect(jsonPath("$.data.email").value("priya.menon@example.com"));

        // Re-login with updated credentials before deleting
        AuthRequestDto updatedLogin = AuthRequestDto.builder()
                .email("priya.menon@example.com")
                .password("Updated@2025")
                .build();

        MvcResult updatedLoginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedLogin)))
                .andExpect(status().isOk())
                .andReturn();

        String updatedAuthHeader = "Bearer " + objectMapper.readTree(updatedLoginResult.getResponse().getContentAsString())
                .get("data").get("accessToken").asText();

        // Delete user cleanly (even with refresh tokens in DB)
        mockMvc.perform(delete("/api/v1/users/{id}", userId)
                        .header(HttpHeaders.AUTHORIZATION, updatedAuthHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("User deleted successfully"));

        // Confirm deleted user's token is rejected
        mockMvc.perform(get("/api/v1/users/{id}", userId)
                        .header(HttpHeaders.AUTHORIZATION, updatedAuthHeader))
                .andExpect(status().isUnauthorized());
    }
}
