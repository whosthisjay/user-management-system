package com.example.usermanagement.controller;

import com.example.usermanagement.config.SecurityConfig;
import com.example.usermanagement.dto.request.CountryRequestDto;
import com.example.usermanagement.dto.response.CountryResponseDto;
import com.example.usermanagement.exception.GlobalExceptionHandler;
import com.example.usermanagement.exception.ResourceNotFoundException;
import com.example.usermanagement.security.JwtAuthenticationEntryPoint;
import com.example.usermanagement.security.JwtAuthenticationFilter;
import com.example.usermanagement.security.JwtService;
import com.example.usermanagement.service.CountryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithAnonymousUser;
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

@WebMvcTest(CountryController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtAuthenticationEntryPoint.class,
        GlobalExceptionHandler.class
})
@WithMockUser(username = "aarav.sharma@example.com")
class CountryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CountryService countryService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    private CountryRequestDto requestDto;
    private CountryResponseDto responseDto;

    @BeforeEach
    void setUp() {
        requestDto = CountryRequestDto.builder()
                .name("India")
                .code("IN")
                .phoneCode("+91")
                .active(true)
                .build();

        responseDto = CountryResponseDto.builder()
                .id(1L)
                .name("India")
                .code("IN")
                .phoneCode("+91")
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @WithAnonymousUser
    @DisplayName("GET /api/v1/countries without JWT returns 401 Unauthorized")
    void getAllCountries_Unauthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/countries"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("POST /api/v1/countries returns 201 Created")
    void createCountry_ReturnsCreated() throws Exception {
        when(countryService.createCountry(any(CountryRequestDto.class))).thenReturn(responseDto);

        mockMvc.perform(post("/api/v1/countries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/countries/1")))
                .andExpect(jsonPath("$.data.code").value("IN"));
    }

    @Test
    @DisplayName("GET /api/v1/countries returns list")
    void getAllCountries_ReturnsList() throws Exception {
        when(countryService.getAllCountries(true)).thenReturn(List.of(responseDto));

        mockMvc.perform(get("/api/v1/countries").param("activeOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("India"));
    }

    @Test
    @DisplayName("GET /api/v1/countries/{id} returns 404 when missing")
    void getCountryById_NotFound() throws Exception {
        when(countryService.getCountryById(99L))
                .thenThrow(new ResourceNotFoundException("Country", "id", 99L));

        mockMvc.perform(get("/api/v1/countries/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    @DisplayName("PUT /api/v1/countries/{id} updates country")
    void updateCountry_ReturnsOk() throws Exception {
        when(countryService.updateCountry(eq(1L), any(CountryRequestDto.class))).thenReturn(responseDto);

        mockMvc.perform(put("/api/v1/countries/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(1));
    }

    @Test
    @DisplayName("DELETE /api/v1/countries/cache clears caches")
    void clearCountryCache_ReturnsOk() throws Exception {
        doNothing().when(countryService).evictAllCountryCaches();

        mockMvc.perform(delete("/api/v1/countries/cache"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Country caches cleared successfully"));
    }
}
