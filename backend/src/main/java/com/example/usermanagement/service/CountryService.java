package com.example.usermanagement.service;

import com.example.usermanagement.dto.request.CountryRequestDto;
import com.example.usermanagement.dto.response.CountryResponseDto;

import java.util.List;

/**
 * Service contract for {@link com.example.usermanagement.entity.Country} master operations.
 */
public interface CountryService {

    CountryResponseDto createCountry(CountryRequestDto requestDto);

    CountryResponseDto getCountryById(Long id);

    List<CountryResponseDto> getAllCountries(Boolean activeOnly);

    CountryResponseDto updateCountry(Long id, CountryRequestDto requestDto);

    void deleteCountry(Long id);

    void evictAllCountryCaches();
}
