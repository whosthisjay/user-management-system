package com.example.usermanagement.service.impl;

import com.example.usermanagement.constant.CacheNames;
import com.example.usermanagement.dto.request.StateRequestDto;
import com.example.usermanagement.dto.response.StateResponseDto;
import com.example.usermanagement.entity.Country;
import com.example.usermanagement.entity.State;
import com.example.usermanagement.exception.DuplicateResourceException;
import com.example.usermanagement.exception.ResourceNotFoundException;
import com.example.usermanagement.mapper.MasterMapper;
import com.example.usermanagement.repository.CountryRepository;
import com.example.usermanagement.repository.StateRepository;
import com.example.usermanagement.service.StateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Default implementation of {@link StateService} with Redis caching annotations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@CacheConfig(cacheNames = CacheNames.STATES)
@Transactional(readOnly = true)
public class StateServiceImpl implements StateService {

    private final StateRepository stateRepository;
    private final CountryRepository countryRepository;
    private final MasterMapper masterMapper;

    @Override
    @Transactional
    @Caching(
            put = @CachePut(key = "#result.id"),
            evict = @CacheEvict(value = CacheNames.STATES_LIST, allEntries = true)
    )
    public StateResponseDto createState(StateRequestDto requestDto) {
        Country country = countryRepository.findById(requestDto.getCountryId())
                .orElseThrow(() -> new ResourceNotFoundException("Country", "id", requestDto.getCountryId()));

        String name = requestDto.getName().trim();
        String code = requestDto.getCode().trim().toUpperCase(Locale.ROOT);

        if (stateRepository.existsByCountryIdAndNameIgnoreCase(country.getId(), name)) {
            throw new DuplicateResourceException("State", "name", name);
        }
        if (stateRepository.existsByCountryIdAndCodeIgnoreCase(country.getId(), code)) {
            throw new DuplicateResourceException("State", "code", code);
        }

        State state = masterMapper.toStateEntity(requestDto);
        state.setName(name);
        state.setCode(code);
        state.setCountry(country);
        state.setActive(requestDto.getActive() == null || requestDto.getActive());

        State saved = stateRepository.save(state);
        log.info("Created state id={} code={} under countryId={}; cached via @CachePut",
                saved.getId(), saved.getCode(), country.getId());
        return masterMapper.toStateResponseDto(saved);
    }

    @Override
    @Cacheable(key = "#id", unless = "#result == null")
    public StateResponseDto getStateById(Long id) {
        log.info("Cache miss for state id={}; querying database", id);
        State state = stateRepository.findWithCountryById(id)
                .orElseThrow(() -> new ResourceNotFoundException("State", "id", id));
        return masterMapper.toStateResponseDto(state);
    }

    @Override
    @Cacheable(
            value = CacheNames.STATES_LIST,
            key = "#activeOnly != null ? 'active_' + #activeOnly : 'all'"
    )
    public List<StateResponseDto> getAllStates(Boolean activeOnly) {
        log.info("Cache miss for states list (activeOnly={}); querying database", activeOnly);
        List<State> states = activeOnly == null
                ? stateRepository.findAllByOrderByNameAsc()
                : stateRepository.findAllByActiveOrderByNameAsc(activeOnly);

        return states.stream()
                .map(masterMapper::toStateResponseDto)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    @Override
    @Cacheable(
            value = CacheNames.STATES_LIST,
            key = "'country_' + #countryId + '_' + (#activeOnly != null ? #activeOnly : 'all')"
    )
    public List<StateResponseDto> getStatesByCountryId(Long countryId, Boolean activeOnly) {
        log.info("Cache miss for states by countryId={} (activeOnly={}); querying database", countryId, activeOnly);
        if (!countryRepository.existsById(countryId)) {
            throw new ResourceNotFoundException("Country", "id", countryId);
        }

        List<State> states = activeOnly == null
                ? stateRepository.findAllByCountryIdOrderByNameAsc(countryId)
                : stateRepository.findAllByCountryIdAndActiveOrderByNameAsc(countryId, activeOnly);

        return states.stream()
                .map(masterMapper::toStateResponseDto)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    @Override
    @Transactional
    @Caching(
            put = @CachePut(key = "#id"),
            evict = @CacheEvict(value = CacheNames.STATES_LIST, allEntries = true)
    )
    public StateResponseDto updateState(Long id, StateRequestDto requestDto) {
        State existing = stateRepository.findWithCountryById(id)
                .orElseThrow(() -> new ResourceNotFoundException("State", "id", id));

        Country country = countryRepository.findById(requestDto.getCountryId())
                .orElseThrow(() -> new ResourceNotFoundException("Country", "id", requestDto.getCountryId()));

        String name = requestDto.getName().trim();
        String code = requestDto.getCode().trim().toUpperCase(Locale.ROOT);

        if (stateRepository.existsByCountryIdAndNameIgnoreCaseAndIdNot(country.getId(), name, id)) {
            throw new DuplicateResourceException("State", "name", name);
        }
        if (stateRepository.existsByCountryIdAndCodeIgnoreCaseAndIdNot(country.getId(), code, id)) {
            throw new DuplicateResourceException("State", "code", code);
        }

        masterMapper.updateStateFromDto(requestDto, existing);
        existing.setName(name);
        existing.setCode(code);
        existing.setCountry(country);
        if (requestDto.getActive() != null) {
            existing.setActive(requestDto.getActive());
        }

        State updated = stateRepository.save(existing);
        log.info("Updated state id={}; refreshed cache via @CachePut and evicted list cache", id);
        return masterMapper.toStateResponseDto(updated);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(key = "#id"),
            @CacheEvict(value = CacheNames.STATES_LIST, allEntries = true)
    })
    public void deleteState(Long id) {
        State state = stateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("State", "id", id));
        stateRepository.delete(state);
        log.info("Deleted state id={} and evicted state caches", id);
    }

    @Override
    @Caching(evict = {
            @CacheEvict(allEntries = true),
            @CacheEvict(value = CacheNames.STATES_LIST, allEntries = true)
    })
    public void evictAllStateCaches() {
        log.info("Evicted all entries from '{}' and '{}' caches", CacheNames.STATES, CacheNames.STATES_LIST);
    }
}
