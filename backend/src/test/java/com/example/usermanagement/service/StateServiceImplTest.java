package com.example.usermanagement.service;

import com.example.usermanagement.dto.request.StateRequestDto;
import com.example.usermanagement.dto.response.StateResponseDto;
import com.example.usermanagement.entity.Country;
import com.example.usermanagement.entity.State;
import com.example.usermanagement.exception.DuplicateResourceException;
import com.example.usermanagement.exception.ResourceNotFoundException;
import com.example.usermanagement.mapper.MasterMapper;
import com.example.usermanagement.repository.CountryRepository;
import com.example.usermanagement.repository.StateRepository;
import com.example.usermanagement.service.impl.StateServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StateServiceImplTest {

    @Mock
    private StateRepository stateRepository;

    @Mock
    private CountryRepository countryRepository;

    @Mock
    private MasterMapper masterMapper;

    @InjectMocks
    private StateServiceImpl stateService;

    private Country country;
    private State state;
    private StateRequestDto requestDto;
    private StateResponseDto responseDto;

    @BeforeEach
    void setUp() {
        country = Country.builder()
                .id(1L)
                .name("India")
                .code("IN")
                .phoneCode("+91")
                .active(true)
                .build();

        state = State.builder()
                .id(10L)
                .name("Karnataka")
                .code("KA")
                .country(country)
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        requestDto = StateRequestDto.builder()
                .name("Karnataka")
                .code("ka")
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
                .build();
    }

    @Test
    @DisplayName("createState links country, normalizes code, and returns DTO")
    void createState_Success() {
        when(countryRepository.findById(1L)).thenReturn(Optional.of(country));
        when(stateRepository.existsByCountryIdAndNameIgnoreCase(1L, "Karnataka")).thenReturn(false);
        when(stateRepository.existsByCountryIdAndCodeIgnoreCase(1L, "KA")).thenReturn(false);
        when(masterMapper.toStateEntity(requestDto)).thenReturn(new State());
        when(stateRepository.save(any(State.class))).thenReturn(state);
        when(masterMapper.toStateResponseDto(state)).thenReturn(responseDto);

        StateResponseDto result = stateService.createState(requestDto);

        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getCountryId()).isEqualTo(1L);
        assertThat(result.getCode()).isEqualTo("KA");
    }

    @Test
    @DisplayName("createState throws ResourceNotFoundException when country does not exist")
    void createState_CountryNotFound() {
        when(countryRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> stateService.createState(requestDto))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(stateRepository, never()).save(any());
    }

    @Test
    @DisplayName("createState throws DuplicateResourceException when state name exists in country")
    void createState_DuplicateName() {
        when(countryRepository.findById(1L)).thenReturn(Optional.of(country));
        when(stateRepository.existsByCountryIdAndNameIgnoreCase(1L, "Karnataka")).thenReturn(true);

        assertThatThrownBy(() -> stateService.createState(requestDto))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    @DisplayName("getStatesByCountryId returns states for valid country")
    void getStatesByCountryId_Success() {
        when(countryRepository.existsById(1L)).thenReturn(true);
        when(stateRepository.findAllByCountryIdOrderByNameAsc(1L)).thenReturn(List.of(state));
        when(masterMapper.toStateResponseDto(state)).thenReturn(responseDto);

        List<StateResponseDto> result = stateService.getStatesByCountryId(1L, null);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Karnataka");
    }
}
