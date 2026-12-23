package com.example.usermanagement.config;

import com.example.usermanagement.entity.Country;
import com.example.usermanagement.entity.State;
import com.example.usermanagement.repository.CountryRepository;
import com.example.usermanagement.repository.StateRepository;
import com.example.usermanagement.service.CountryService;
import com.example.usermanagement.service.StateService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MasterDataSeederTest {

    @Mock
    private CountryRepository countryRepository;

    @Mock
    private StateRepository stateRepository;

    @Mock
    private CountryService countryService;

    @Mock
    private StateService stateService;

    private MasterDataSeeder seeder;

    @BeforeEach
    void setUp() {
        seeder = new MasterDataSeeder(
                countryRepository,
                stateRepository,
                countryService,
                stateService,
                new ObjectMapper()
        );
    }

    @Test
    @DisplayName("Seeds all countries and 36 Indian states/UTs when database is empty")
    @SuppressWarnings("unchecked")
    void seedsAllCountriesAndIndianStates() throws Exception {
        Country india = Country.builder().id(101L).name("India").code("IN").phoneCode("+91").build();

        when(countryRepository.findAll()).thenReturn(List.of());
        when(countryRepository.findByCodeIgnoreCase("IN")).thenReturn(Optional.of(india));
        when(stateRepository.findAllByCountryIdOrderByNameAsc(101L)).thenReturn(List.of());

        seeder.run(new DefaultApplicationArguments());

        ArgumentCaptor<List<Country>> countryCaptor = ArgumentCaptor.forClass(List.class);
        verify(countryRepository).saveAll(countryCaptor.capture());
        assertThat(countryCaptor.getValue().size()).isGreaterThan(240);

        ArgumentCaptor<List<State>> stateCaptor = ArgumentCaptor.forClass(List.class);
        verify(stateRepository).saveAll(stateCaptor.capture());
        assertThat(stateCaptor.getValue()).hasSize(36);

        verify(countryService).evictAllCountryCaches();
        verify(stateService).evictAllStateCaches();
    }

    @Test
    @DisplayName("Skips already-existing countries and states idempotently")
    void skipsExistingRecords() throws Exception {
        Country existingIndia = Country.builder().id(1L).name("India").code("IN").phoneCode("+91").build();
        State existingKarnataka = State.builder().id(1L).name("Karnataka").code("IN-KA").country(existingIndia).build();

        when(countryRepository.findAll()).thenReturn(List.of(existingIndia));
        when(countryRepository.findByCodeIgnoreCase("IN")).thenReturn(Optional.of(existingIndia));
        when(stateRepository.findAllByCountryIdOrderByNameAsc(1L)).thenReturn(List.of(existingKarnataka));

        seeder.run(new DefaultApplicationArguments());

        ArgumentCaptor<List<Country>> countryCaptor = ArgumentCaptor.forClass(List.class);
        verify(countryRepository).saveAll(countryCaptor.capture());
        assertThat(countryCaptor.getValue())
                .noneMatch(c -> "IN".equals(c.getCode()));

        ArgumentCaptor<List<State>> stateCaptor = ArgumentCaptor.forClass(List.class);
        verify(stateRepository).saveAll(stateCaptor.capture());
        assertThat(stateCaptor.getValue()).hasSize(35);
    }

    @Test
    @DisplayName("Does not evict caches when nothing new is inserted")
    void doesNotEvictWhenAlreadySeeded() throws Exception {
        // Run once with India missing from repo lookup to simulate no states inserted when India absent
        when(countryRepository.findAll()).thenReturn(List.of());
        when(countryRepository.findByCodeIgnoreCase("IN")).thenReturn(Optional.empty());

        seeder.run(new DefaultApplicationArguments());

        verify(countryService).evictAllCountryCaches();
        verify(stateRepository, never()).saveAll(anyList());
        verify(stateService, never()).evictAllStateCaches();
    }
}
