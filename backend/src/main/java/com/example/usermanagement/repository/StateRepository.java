package com.example.usermanagement.repository;

import com.example.usermanagement.entity.State;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link State} master records.
 */
@Repository
public interface StateRepository extends JpaRepository<State, Long> {

    @EntityGraph(attributePaths = "country")
    Optional<State> findWithCountryById(Long id);

    @EntityGraph(attributePaths = "country")
    List<State> findAllByOrderByNameAsc();

    @EntityGraph(attributePaths = "country")
    List<State> findAllByActiveOrderByNameAsc(boolean active);

    @EntityGraph(attributePaths = "country")
    List<State> findAllByCountryIdOrderByNameAsc(Long countryId);

    @EntityGraph(attributePaths = "country")
    List<State> findAllByCountryIdAndActiveOrderByNameAsc(Long countryId, boolean active);

    boolean existsByCountryId(Long countryId);

    boolean existsByCountryIdAndNameIgnoreCase(Long countryId, String name);

    boolean existsByCountryIdAndCodeIgnoreCase(Long countryId, String code);

    boolean existsByCountryIdAndNameIgnoreCaseAndIdNot(Long countryId, String name, Long id);

    boolean existsByCountryIdAndCodeIgnoreCaseAndIdNot(Long countryId, String code, Long id);
}
