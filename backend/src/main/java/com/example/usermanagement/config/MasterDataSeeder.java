package com.example.usermanagement.config;

import com.example.usermanagement.entity.Country;
import com.example.usermanagement.entity.State;
import com.example.usermanagement.repository.CountryRepository;
import com.example.usermanagement.repository.StateRepository;
import com.example.usermanagement.service.CountryService;
import com.example.usermanagement.service.StateService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Idempotently seeds ISO countries and all 28 Indian states + 8 union territories
 * on application startup without disturbing existing records.
 */
@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class MasterDataSeeder implements ApplicationRunner {

    private static final String COUNTRIES_RESOURCE = "data/countries.json";
    private static final String INDIA_STATES_RESOURCE = "data/india-states.json";
    private static final String INDIA_CODE = "IN";

    private final CountryRepository countryRepository;
    private final StateRepository stateRepository;
    private final CountryService countryService;
    private final StateService stateService;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        int countriesInserted = seedCountries();
        int statesInserted = seedIndiaStates();

        if (countriesInserted > 0) {
            countryService.evictAllCountryCaches();
        }
        if (statesInserted > 0) {
            stateService.evictAllStateCaches();
        }

        if (countriesInserted > 0 || statesInserted > 0) {
            log.info("Master data seeding complete: inserted {} countries and {} Indian states/UTs",
                    countriesInserted, statesInserted);
        }
    }

    private int seedCountries() throws IOException {
        List<CountrySeed> seeds = readJsonList(COUNTRIES_RESOURCE, new TypeReference<>() {});
        List<Country> existing = countryRepository.findAll();

        Set<String> existingCodes = existing.stream()
                .map(c -> c.getCode().toUpperCase(Locale.ROOT))
                .collect(Collectors.toSet());
        Set<String> existingNames = existing.stream()
                .map(c -> c.getName().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());

        List<Country> toInsert = new ArrayList<>();
        for (CountrySeed seed : seeds) {
            String code = seed.code().trim().toUpperCase(Locale.ROOT);
            String name = seed.name().trim();
            if (!existingCodes.contains(code) && !existingNames.contains(name.toLowerCase(Locale.ROOT))) {
                toInsert.add(Country.builder()
                        .name(name)
                        .code(code)
                        .phoneCode(seed.phoneCode().trim())
                        .active(true)
                        .build());
                existingCodes.add(code);
                existingNames.add(name.toLowerCase(Locale.ROOT));
            }
        }

        if (!toInsert.isEmpty()) {
            countryRepository.saveAll(toInsert);
        }
        return toInsert.size();
    }

    private int seedIndiaStates() throws IOException {
        Country india = countryRepository.findByCodeIgnoreCase(INDIA_CODE).orElse(null);
        if (india == null) {
            log.warn("Country with code '{}' not found; skipping Indian state seeding", INDIA_CODE);
            return 0;
        }

        List<StateSeed> seeds = readJsonList(INDIA_STATES_RESOURCE, new TypeReference<>() {});
        List<State> existing = stateRepository.findAllByCountryIdOrderByNameAsc(india.getId());

        Set<String> existingCodes = existing.stream()
                .map(s -> s.getCode().toUpperCase(Locale.ROOT))
                .collect(Collectors.toSet());
        Set<String> existingNames = existing.stream()
                .map(s -> s.getName().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());

        List<State> toInsert = new ArrayList<>();
        for (StateSeed seed : seeds) {
            String code = seed.code().trim().toUpperCase(Locale.ROOT);
            String name = seed.name().trim();
            if (!existingCodes.contains(code) && !existingNames.contains(name.toLowerCase(Locale.ROOT))) {
                toInsert.add(State.builder()
                        .name(name)
                        .code(code)
                        .country(india)
                        .active(true)
                        .build());
                existingCodes.add(code);
                existingNames.add(name.toLowerCase(Locale.ROOT));
            }
        }

        if (!toInsert.isEmpty()) {
            stateRepository.saveAll(toInsert);
        }
        return toInsert.size();
    }

    private <T> List<T> readJsonList(String path, TypeReference<List<T>> typeRef) throws IOException {
        ClassPathResource resource = new ClassPathResource(path);
        try (InputStream is = resource.getInputStream()) {
            return objectMapper.readValue(is, typeRef);
        }
    }

    private record CountrySeed(String name, String code, String phoneCode) {
    }

    private record StateSeed(String name, String code) {
    }
}
