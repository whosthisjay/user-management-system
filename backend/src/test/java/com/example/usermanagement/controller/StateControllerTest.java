package com.example.usermanagement.controller;

import com.example.usermanagement.config.SecurityConfig;
import com.example.usermanagement.dto.request.StateRequestDto;
import com.example.usermanagement.dto.response.StateResponseDto;
import com.example.usermanagement.exception.GlobalExceptionHandler;
import com.example.usermanagement.security.JwtAuthenticationEntryPoint;
import com.example.usermanagement.security.JwtAuthenticationFilter;
import com.example.usermanagement.security.JwtService;
import com.example.usermanagement.service.StateService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StateController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtAuthenticationEntryPoint.class,
        GlobalExceptionHandler.class
})
@WithMockUser(username = "aarav.sharma@example.com")
class StateControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private StateService stateService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    private StateRequestDto requestDto;
    private StateResponseDto responseDto;

    @BeforeEach
    void setUp() {
        requestDto = StateRequestDto.builder()
                .name("Karnataka")
                .code("KA")
                .countryId(1L)
                .active(true)
                .build();

        responseDto = StateResponseDto.builder()
                .id(10L)
                .name("Karnataka")
                .code("KA")
                .countryId(1L)
                .countryName("India")
                .countryCode("IN")
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("POST /api/v1/states returns 201 Created")
    void createState_ReturnsCreated() throws Exception {
        when(stateService.createState(any(StateRequestDto.class))).thenReturn(responseDto);

        mockMvc.perform(post("/api/v1/states")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/states/10")))
                .andExpect(jsonPath("$.data.code").value("KA"))
                .andExpect(jsonPath("$.data.countryName").value("India"));
    }

    @Test
    @DisplayName("GET /api/v1/states/country/{countryId} returns states for country")
    void getStatesByCountryId_ReturnsList() throws Exception {
        when(stateService.getStatesByCountryId(1L, true)).thenReturn(List.of(responseDto));

        mockMvc.perform(get("/api/v1/states/country/1").param("activeOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("Karnataka"));
    }

    @Test
    @DisplayName("PUT /api/v1/states/{id} updates state")
    void updateState_ReturnsOk() throws Exception {
        when(stateService.updateState(eq(10L), any(StateRequestDto.class))).thenReturn(responseDto);

        mockMvc.perform(put("/api/v1/states/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(10));
    }

    @Test
    @DisplayName("DELETE /api/v1/states/cache clears caches")
    void clearStateCache_ReturnsOk() throws Exception {
        doNothing().when(stateService).evictAllStateCaches();

        mockMvc.perform(delete("/api/v1/states/cache"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("State caches cleared successfully"));
    }
}
