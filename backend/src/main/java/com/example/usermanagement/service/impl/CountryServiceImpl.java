package com.example.usermanagement.service.impl;

import com.example.usermanagement.constant.CacheNames;
import com.example.usermanagement.dto.request.CountryRequestDto;
import com.example.usermanagement.dto.response.CountryResponseDto;
import com.example.usermanagement.entity.Country;
import com.example.usermanagement.exception.DuplicateResourceException;
import com.example.usermanagement.exception.ResourceNotFoundException;
import com.example.usermanagement.mapper.MasterMapper;
import com.example.usermanagement.repository.CountryRepository;
import com.example.usermanagement.repository.StateRepository;
import com.example.usermanagement.service.CountryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Default implementation of {@link CountryService} with Redis caching annotations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@CacheConfig(cacheNames = CacheNames.COUNTRIES)
@Transactional(readOnly = true)
public class CountryServiceImpl implements CountryService {

    private final CountryRepository countryRepository;
    private final StateRepository stateRepository;
    private final MasterMapper masterMapper;

    @Override
    @Transactional
    @Caching(
            put = @CachePut(key = "#result.id"),
            evict = @CacheEvict(value = CacheNames.COUNTRIES_LIST, allEntries = true)
    )
    public CountryResponseDto createCountry(CountryRequestDto requestDto) {
        String name = requestDto.getName().trim();
        String code = requestDto.getCode().trim().toUpperCase(Locale.ROOT);
        String phoneCode = requestDto.getPhoneCode().trim();

        if (countryRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Country", "name", name);
        }
        if (countryRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Country", "code", code);
        }

        Country country = masterMapper.toCountryEntity(requestDto);
        country.setName(name);
        country.setCode(code);
        country.setPhoneCode(phoneCode);
        country.setActive(requestDto.getActive() == null || requestDto.getActive());

        Country saved = countryRepository.save(country);
        log.info("Created country id={} code={}; cached via @CachePut", saved.getId(), saved.getCode());
        return masterMapper.toCountryResponseDto(saved);
    }

    @Override
    @Cacheable(key = "#id", unless = "#result == null")
    public CountryResponseDto getCountryById(Long id) {
        log.info("Cache miss for country id={}; querying database", id);
        Country country = countryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Country", "id", id));
        return masterMapper.toCountryResponseDto(country);
    }

    @Override
    @Cacheable(
            value = CacheNames.COUNTRIES_LIST,
            key = "#activeOnly != null ? 'active_' + #activeOnly : 'all'"
    )
    public List<CountryResponseDto> getAllCountries(Boolean activeOnly) {
        log.info("Cache miss for countries list (activeOnly={}); querying database", activeOnly);
        List<Country> countries = activeOnly == null
                ? countryRepository.findAllByOrderByNameAsc()
                : countryRepository.findAllByActiveOrderByNameAsc(activeOnly);

        return countries.stream()
                .map(masterMapper::toCountryResponseDto)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    @Override
    @Transactional
    @Caching(
            put = @CachePut(key = "#id"),
            evict = {
                    @CacheEvict(value = CacheNames.COUNTRIES_LIST, allEntries = true),
                    @CacheEvict(value = CacheNames.STATES, allEntries = true),
                    @CacheEvict(value = CacheNames.STATES_LIST, allEntries = true)
            }
    )
    public CountryResponseDto updateCountry(Long id, CountryRequestDto requestDto) {
        Country existing = countryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Country", "id", id));

        String name = requestDto.getName().trim();
        String code = requestDto.getCode().trim().toUpperCase(Locale.ROOT);
        String phoneCode = requestDto.getPhoneCode().trim();

        if (countryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException("Country", "name", name);
        }
        if (countryRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new DuplicateResourceException("Country", "code", code);
        }

        masterMapper.updateCountryFromDto(requestDto, existing);
        existing.setName(name);
        existing.setCode(code);
        existing.setPhoneCode(phoneCode);
        if (requestDto.getActive() != null) {
            existing.setActive(requestDto.getActive());
        }

        Country updated = countryRepository.save(existing);
        log.info("Updated country id={}; refreshed cache via @CachePut and evicted dependent caches", id);
        return masterMapper.toCountryResponseDto(updated);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(key = "#id"),
            @CacheEvict(value = CacheNames.COUNTRIES_LIST, allEntries = true),
            @CacheEvict(value = CacheNames.STATES, allEntries = true),
            @CacheEvict(value = CacheNames.STATES_LIST, allEntries = true)
    })
    public void deleteCountry(Long id) {
        Country country = countryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Country", "id", id));

        if (stateRepository.existsByCountryId(id)) {
            throw new DataIntegrityViolationException(
                    "Cannot delete country with id '" + id + "' while states are still associated with it"
            );
        }

        countryRepository.delete(country);
        log.info("Deleted country id={} and evicted caches", id);
    }

    @Override
    @Caching(evict = {
            @CacheEvict(allEntries = true),
            @CacheEvict(value = CacheNames.COUNTRIES_LIST, allEntries = true)
    })
    public void evictAllCountryCaches() {
        log.info("Evicted all entries from '{}' and '{}' caches", CacheNames.COUNTRIES, CacheNames.COUNTRIES_LIST);
    }
}
