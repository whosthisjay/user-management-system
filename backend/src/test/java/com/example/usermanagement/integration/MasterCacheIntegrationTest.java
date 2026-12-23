package com.example.usermanagement.integration;

import com.example.usermanagement.config.TestCacheConfig;
import com.example.usermanagement.constant.CacheNames;
import com.example.usermanagement.dto.request.CountryRequestDto;
import com.example.usermanagement.dto.request.StateRequestDto;
import com.example.usermanagement.dto.request.UserRequestDto;
import com.example.usermanagement.enums.Gender;
import com.example.usermanagement.repository.CountryRepository;
import com.example.usermanagement.repository.RefreshTokenRepository;
import com.example.usermanagement.repository.StateRepository;
import com.example.usermanagement.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestCacheConfig.class)
class MasterCacheIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CacheManager cacheManager;

    @MockitoSpyBean
    private CountryRepository countryRepository;

    @MockitoSpyBean
    private StateRepository stateRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserRepository userRepository;

    private String authHeader;

    @BeforeEach
    void setUp() throws Exception {
        stateRepository.deleteAll();
        countryRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();

        cacheManager.getCacheNames().forEach(name ->
                Objects.requireNonNull(cacheManager.getCache(name)).clear()
        );

        UserRequestDto registerDto = UserRequestDto.builder()
                .name("Cache Tester")
                .age(30)
                .address("10 MG Road, Bengaluru")
                .mobileNumber("9988776655")
                .email("cache.tester@example.com")
                .password("Cache@2026")
                .gender(Gender.MALE)
                .hobbies(List.of("Coding"))
                .build();

        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerDto)))
                .andExpect(status().isCreated())
                .andReturn();

        String accessToken = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("data").get("accessToken").asText();
        authHeader = "Bearer " + accessToken;
    }

    @Test
    @DisplayName("Country & State APIs verify @CachePut, @Cacheable, @CacheEvict, and @Caching behavior")
    void countryAndStateCachingLifecycle() throws Exception {
        // 1. Create Country -> @CachePut populates 'countries' cache immediately
        CountryRequestDto indiaRequest = CountryRequestDto.builder()
                .name("India")
                .code("IN")
                .phoneCode("+91")
                .active(true)
                .build();

        MvcResult countryResult = mockMvc.perform(post("/api/v1/countries")
                        .header(HttpHeaders.AUTHORIZATION, authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(indiaRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value("IN"))
                .andReturn();

        long countryId = objectMapper.readTree(countryResult.getResponse().getContentAsString())
                .get("data").get("id").asLong();

        assertThat(Objects.requireNonNull(cacheManager.getCache(CacheNames.COUNTRIES)).get(countryId)).isNotNull();

        // 2. GET country by ID -> served from @CachePut / @Cacheable without querying DB
        mockMvc.perform(get("/api/v1/countries/{id}", countryId)
                        .header(HttpHeaders.AUTHORIZATION, authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("India"));

        verify(countryRepository, times(0)).findById(countryId);

        // 3. GET all countries twice -> repository queried only once due to @Cacheable
        mockMvc.perform(get("/api/v1/countries").header(HttpHeaders.AUTHORIZATION, authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
        mockMvc.perform(get("/api/v1/countries").header(HttpHeaders.AUTHORIZATION, authHeader))
                .andExpect(status().isOk());

        verify(countryRepository, times(1)).findAllByOrderByNameAsc();

        // 4. Create State -> @CachePut populates 'states' cache and evicts 'states_list'
        StateRequestDto stateRequest = StateRequestDto.builder()
                .name("Karnataka")
                .code("KA")
                .countryId(countryId)
                .active(true)
                .build();

        MvcResult stateResult = mockMvc.perform(post("/api/v1/states")
                        .header(HttpHeaders.AUTHORIZATION, authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(stateRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.countryCode").value("IN"))
                .andReturn();

        long stateId = objectMapper.readTree(stateResult.getResponse().getContentAsString())
                .get("data").get("id").asLong();

        // GET state by ID -> cache hit (0 DB calls)
        mockMvc.perform(get("/api/v1/states/{id}", stateId)
                        .header(HttpHeaders.AUTHORIZATION, authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Karnataka"));

        verify(stateRepository, times(0)).findWithCountryById(stateId);

        // GET states by countryId twice -> repository queried only once
        mockMvc.perform(get("/api/v1/states/country/{countryId}", countryId)
                        .header(HttpHeaders.AUTHORIZATION, authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].code").value("KA"));
        mockMvc.perform(get("/api/v1/states/country/{countryId}", countryId)
                        .header(HttpHeaders.AUTHORIZATION, authHeader))
                .andExpect(status().isOk());

        verify(stateRepository, times(1)).findAllByCountryIdOrderByNameAsc(countryId);

        // 5. Update Country -> refreshes country cache (@CachePut) and evicts states cache (@CacheEvict)
        CountryRequestDto updatedIndia = CountryRequestDto.builder()
                .name("Republic of India")
                .code("IND")
                .phoneCode("+91")
                .active(true)
                .build();

        mockMvc.perform(put("/api/v1/countries/{id}", countryId)
                        .header(HttpHeaders.AUTHORIZATION, authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedIndia)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Republic of India"));

        assertThat(Objects.requireNonNull(cacheManager.getCache(CacheNames.STATES)).get(stateId)).isNull();

        // Fetching state again now reflects updated countryName from DB
        mockMvc.perform(get("/api/v1/states/{id}", stateId)
                        .header(HttpHeaders.AUTHORIZATION, authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.countryName").value("Republic of India"));

        // 6. Delete country while state exists -> 409 Conflict
        mockMvc.perform(delete("/api/v1/countries/{id}", countryId)
                        .header(HttpHeaders.AUTHORIZATION, authHeader))
                .andExpect(status().isConflict());

        // 7. Delete state then delete country -> @CacheEvict clears entries
        mockMvc.perform(delete("/api/v1/states/{id}", stateId)
                        .header(HttpHeaders.AUTHORIZATION, authHeader))
                .andExpect(status().isOk());

        assertThat(Objects.requireNonNull(cacheManager.getCache(CacheNames.STATES)).get(stateId)).isNull();

        mockMvc.perform(delete("/api/v1/countries/{id}", countryId)
                        .header(HttpHeaders.AUTHORIZATION, authHeader))
                .andExpect(status().isOk());

        assertThat(Objects.requireNonNull(cacheManager.getCache(CacheNames.COUNTRIES)).get(countryId)).isNull();
    }
}
