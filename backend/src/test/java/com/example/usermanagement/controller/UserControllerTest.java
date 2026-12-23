package com.example.usermanagement.controller;

import com.example.usermanagement.config.SecurityConfig;
import com.example.usermanagement.dto.request.UserPatchRequestDto;
import com.example.usermanagement.dto.request.UserRequestDto;
import com.example.usermanagement.dto.response.PagedResponse;
import com.example.usermanagement.dto.response.UserResponseDto;
import com.example.usermanagement.enums.Gender;
import com.example.usermanagement.exception.DuplicateResourceException;
import com.example.usermanagement.exception.GlobalExceptionHandler;
import com.example.usermanagement.exception.ResourceNotFoundException;
import com.example.usermanagement.security.JwtAuthenticationEntryPoint;
import com.example.usermanagement.security.JwtAuthenticationFilter;
import com.example.usermanagement.security.JwtService;
import com.example.usermanagement.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtAuthenticationEntryPoint.class,
        GlobalExceptionHandler.class
})
@WithMockUser(username = "aarav.sharma@example.com")
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    private UserRequestDto validRequest;
    private UserResponseDto responseDto;

    @BeforeEach
    void setUp() {
        validRequest = UserRequestDto.builder()
                .name("Aarav Sharma")
                .age(28)
                .address("221B Baker Street, Bengaluru")
                .mobileNumber("9876543210")
                .email("aarav.sharma@example.com")
                .password("Secure@123")
                .gender(Gender.MALE)
                .hobbies(List.of("Reading", "Cycling"))
                .build();

        responseDto = UserResponseDto.builder()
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
    }

    @Test
    @WithAnonymousUser
    @DisplayName("GET /api/v1/users without JWT returns 401 Unauthorized")
    void getAllUsers_Unauthenticated_ReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.errorCode").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("POST /api/v1/users returns 201 Created with Location header and wrapped UserResponseDto")
    void createUser_ReturnsCreated() throws Exception {
        when(userService.createUser(any(UserRequestDto.class))).thenReturn(responseDto);

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/users/1")))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("User registered successfully"))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.email").value("aarav.sharma@example.com"))
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andExpect(jsonPath("$.path").value("/api/v1/users"));
    }

    @Test
    @DisplayName("POST /api/v1/users returns 400 Bad Request with field validationErrors when invalid")
    void createUser_ValidationFailure() throws Exception {
        UserRequestDto invalidRequest = UserRequestDto.builder()
                .name("A")
                .age(0)
                .address("")
                .mobileNumber("12345")
                .email("invalid-email")
                .password("weak")
                .gender(null)
                .hobbies(List.of())
                .build();

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.validationErrors.name").exists())
                .andExpect(jsonPath("$.validationErrors.age").exists())
                .andExpect(jsonPath("$.validationErrors.mobileNumber").exists())
                .andExpect(jsonPath("$.validationErrors.email").exists())
                .andExpect(jsonPath("$.validationErrors.password").exists())
                .andExpect(jsonPath("$.validationErrors.gender").exists())
                .andExpect(jsonPath("$.validationErrors.hobbies").exists());
    }

    @Test
    @DisplayName("POST /api/v1/users returns 400 Bad Request for invalid enum value")
    void createUser_InvalidEnum() throws Exception {
        String invalidJson = """
                {
                  "name": "Aarav Sharma",
                  "age": 28,
                  "address": "221B Baker Street",
                  "mobileNumber": "9876543210",
                  "email": "aarav@example.com",
                  "password": "Secure@123",
                  "gender": "UNKNOWN_GENDER",
                  "hobbies": ["Reading"]
                }
                """;

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorCode").value("MALFORMED_REQUEST"));
    }

    @Test
    @DisplayName("POST /api/v1/users returns 409 Conflict when email/mobile already exists")
    void createUser_DuplicateConflict() throws Exception {
        when(userService.createUser(any(UserRequestDto.class)))
                .thenThrow(new DuplicateResourceException("User", "email", "aarav.sharma@example.com"));

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.errorCode").value("DUPLICATE_RESOURCE"));
    }

    @Test
    @DisplayName("GET /api/v1/users returns 200 OK with PagedResponse")
    void getAllUsers_ReturnsPagedResponse() throws Exception {
        PagedResponse<UserResponseDto> pagedResponse = PagedResponse.<UserResponseDto>builder()
                .content(List.of(responseDto))
                .pageNumber(0)
                .pageSize(10)
                .totalElements(1)
                .totalPages(1)
                .last(true)
                .build();

        when(userService.getAllUsers(0, 10, "id", "asc", "aarav")).thenReturn(pagedResponse);

        mockMvc.perform(get("/api/v1/users")
                        .param("page", "0")
                        .param("size", "10")
                        .param("sortBy", "id")
                        .param("sortDir", "asc")
                        .param("search", "aarav"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].id").value(1))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.last").value(true));
    }

    @Test
    @DisplayName("GET /api/v1/users/{id} returns 404 Not Found when user is missing")
    void getUserById_NotFound() throws Exception {
        when(userService.getUserById(99L))
                .thenThrow(new ResourceNotFoundException("User", "id", 99L));

        mockMvc.perform(get("/api/v1/users/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.errorCode").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    @DisplayName("PUT /api/v1/users/{id} returns 200 OK with updated user")
    void updateUser_ReturnsOk() throws Exception {
        when(userService.updateUser(eq(1L), any(UserRequestDto.class))).thenReturn(responseDto);

        mockMvc.perform(put("/api/v1/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("User updated successfully"))
                .andExpect(jsonPath("$.data.id").value(1));
    }

    @Test
    @DisplayName("PATCH /api/v1/users/{id} returns 200 OK with partially updated user")
    void patchUser_ReturnsOk() throws Exception {
        UserPatchRequestDto patchDto = UserPatchRequestDto.builder()
                .name("Aarav Verma")
                .build();
        responseDto.setName("Aarav Verma");

        when(userService.patchUser(eq(1L), any(UserPatchRequestDto.class))).thenReturn(responseDto);

        mockMvc.perform(patch("/api/v1/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(patchDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Aarav Verma"));
    }

    @Test
    @DisplayName("DELETE /api/v1/users/{id} returns 200 OK with confirmation message")
    void deleteUser_ReturnsOk() throws Exception {
        doNothing().when(userService).deleteUser(1L);

        mockMvc.perform(delete("/api/v1/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("User deleted successfully"))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    @Test
    @DisplayName("DataIntegrityViolationException is mapped to 409 Conflict")
    void dataIntegrityViolation_ReturnsConflict() throws Exception {
        when(userService.createUser(any(UserRequestDto.class)))
                .thenThrow(new DataIntegrityViolationException("Unique constraint violation"));

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.errorCode").value("DATA_INTEGRITY_VIOLATION"));
    }

    @Test
    @DisplayName("Unhandled exception returns 500 Internal Server Error without leaking details")
    void unhandledException_ReturnsSafeError() throws Exception {
        doThrow(new RuntimeException("Sensitive DB connection string leak"))
                .when(userService).deleteUser(1L);

        mockMvc.perform(delete("/api/v1/users/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.errorCode").value("INTERNAL_SERVER_ERROR"))
                .andExpect(jsonPath("$.message").value("An unexpected internal error occurred. Please try again later."));
    }
}
