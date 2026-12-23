package com.example.usermanagement.service;

import com.example.usermanagement.dto.request.StateRequestDto;
import com.example.usermanagement.dto.response.StateResponseDto;

import java.util.List;

/**
 * Service contract for {@link com.example.usermanagement.entity.State} master operations.
 */
public interface StateService {

    StateResponseDto createState(StateRequestDto requestDto);

    StateResponseDto getStateById(Long id);

    List<StateResponseDto> getAllStates(Boolean activeOnly);

    List<StateResponseDto> getStatesByCountryId(Long countryId, Boolean activeOnly);

    StateResponseDto updateState(Long id, StateRequestDto requestDto);

    void deleteState(Long id);

    void evictAllStateCaches();
}
