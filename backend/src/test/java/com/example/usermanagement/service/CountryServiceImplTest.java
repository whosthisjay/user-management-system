package com.example.usermanagement.service;

import com.example.usermanagement.dto.request.CountryRequestDto;
import com.example.usermanagement.dto.response.CountryResponseDto;
import com.example.usermanagement.entity.Country;
import com.example.usermanagement.exception.DuplicateResourceException;
import com.example.usermanagement.exception.ResourceNotFoundException;
import com.example.usermanagement.mapper.MasterMapper;
import com.example.usermanagement.repository.CountryRepository;
import com.example.usermanagement.repository.StateRepository;
import com.example.usermanagement.service.impl.CountryServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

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
class CountryServiceImplTest {

    @Mock
    private CountryRepository countryRepository;

    @Mock
    private StateRepository stateRepository;

    @Mock
    private MasterMapper masterMapper;

    @InjectMocks
    private CountryServiceImpl countryService;

    private CountryRequestDto requestDto;
    private Country country;
    private CountryResponseDto responseDto;

    @BeforeEach
    void setUp() {
        requestDto = CountryRequestDto.builder()
                .name("India")
                .code("in")
                .phoneCode("+91")
                .active(true)
                .build();

        country = Country.builder()
                .id(1L)
                .name("India")
                .code("IN")
                .phoneCode("+91")
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        responseDto = CountryResponseDto.builder()
                .id(1L)
                .name("India")
                .code("IN")
                .phoneCode("+91")
                .active(true)
                .createdAt(country.getCreatedAt())
                .updatedAt(country.getUpdatedAt())
                .build();
    }

    @Test
    @DisplayName("createCountry normalizes code to uppercase and returns DTO")
    void createCountry_Success() {
        when(countryRepository.existsByNameIgnoreCase("India")).thenReturn(false);
        when(countryRepository.existsByCodeIgnoreCase("IN")).thenReturn(false);
        when(masterMapper.toCountryEntity(requestDto)).thenReturn(new Country());
        when(countryRepository.save(any(Country.class))).thenReturn(country);
        when(masterMapper.toCountryResponseDto(country)).thenReturn(responseDto);

        CountryResponseDto result = countryService.createCountry(requestDto);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getCode()).isEqualTo("IN");
        verify(countryRepository).save(any(Country.class));
    }

    @Test
    @DisplayName("createCountry throws DuplicateResourceException when code already exists")
    void createCountry_DuplicateCode() {
        when(countryRepository.existsByNameIgnoreCase("India")).thenReturn(false);
        when(countryRepository.existsByCodeIgnoreCase("IN")).thenReturn(true);

        assertThatThrownBy(() -> countryService.createCountry(requestDto))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("code");

        verify(countryRepository, never()).save(any());
    }

    @Test
    @DisplayName("getCountryById throws ResourceNotFoundException when missing")
    void getCountryById_NotFound() {
        when(countryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> countryService.getCountryById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("getAllCountries filters active records when activeOnly is supplied")
    void getAllCountries_ActiveFilter() {
        when(countryRepository.findAllByActiveOrderByNameAsc(true)).thenReturn(List.of(country));
        when(masterMapper.toCountryResponseDto(country)).thenReturn(responseDto);

        List<CountryResponseDto> result = countryService.getAllCountries(true);

        assertThat(result).hasSize(1);
        verify(countryRepository).findAllByActiveOrderByNameAsc(true);
    }

    @Test
    @DisplayName("deleteCountry throws DataIntegrityViolationException when states are linked")
    void deleteCountry_LinkedStates() {
        when(countryRepository.findById(1L)).thenReturn(Optional.of(country));
        when(stateRepository.existsByCountryId(1L)).thenReturn(true);

        assertThatThrownBy(() -> countryService.deleteCountry(1L))
                .isInstanceOf(DataIntegrityViolationException.class);

        verify(countryRepository, never()).delete(any());
    }
}
