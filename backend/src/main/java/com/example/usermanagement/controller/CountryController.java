package com.example.usermanagement.controller;

import com.example.usermanagement.config.OpenApiConfig;
import com.example.usermanagement.dto.request.CountryRequestDto;
import com.example.usermanagement.dto.response.ApiResponse;
import com.example.usermanagement.dto.response.CountryResponseDto;
import com.example.usermanagement.dto.response.ErrorDetails;
import com.example.usermanagement.service.CountryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * REST controller for Country master CRUD operations backed by Redis caching.
 */
@RestController
@RequestMapping("/api/v1/countries")
@RequiredArgsConstructor
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
@Tag(name = "Country Master", description = "Redis-cached master endpoints for managing countries")
public class CountryController {

    private final CountryService countryService;

    @PostMapping
    @Operation(summary = "Create a country", description = "Creates a new country record, populates Redis via @CachePut, and evicts the country list cache.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Country created successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Validation error or malformed JSON",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Duplicate country name or code",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            )
    })
    public ResponseEntity<ApiResponse<CountryResponseDto>> createCountry(
            @Valid @RequestBody CountryRequestDto requestDto,
            HttpServletRequest request
    ) {
        CountryResponseDto created = countryService.createCountry(requestDto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();

        return ResponseEntity.created(location)
                .body(ApiResponse.success(created, "Country created successfully", request.getRequestURI()));
    }

    @GetMapping
    @Operation(summary = "List all countries", description = "Retrieves all countries ordered by name (cached via @Cacheable).")
    public ResponseEntity<ApiResponse<List<CountryResponseDto>>> getAllCountries(
            @Parameter(description = "Optional active status filter (true/false)")
            @RequestParam(required = false) Boolean activeOnly,
            HttpServletRequest request
    ) {
        List<CountryResponseDto> countries = countryService.getAllCountries(activeOnly);
        return ResponseEntity.ok(
                ApiResponse.success(countries, "Countries retrieved successfully", request.getRequestURI())
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get country by ID", description = "Retrieves a single country by ID (cached via @Cacheable).")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Country retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Country not found",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            )
    })
    public ResponseEntity<ApiResponse<CountryResponseDto>> getCountryById(
            @Parameter(description = "Country ID", example = "1")
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        CountryResponseDto country = countryService.getCountryById(id);
        return ResponseEntity.ok(
                ApiResponse.success(country, "Country retrieved successfully", request.getRequestURI())
        );
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update country by ID", description = "Updates a country, refreshes its cache entry via @CachePut, and evicts dependent caches.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Country updated successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Country not found",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Duplicate country name or code",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            )
    })
    public ResponseEntity<ApiResponse<CountryResponseDto>> updateCountry(
            @Parameter(description = "Country ID", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody CountryRequestDto requestDto,
            HttpServletRequest request
    ) {
        CountryResponseDto updated = countryService.updateCountry(id, requestDto);
        return ResponseEntity.ok(
                ApiResponse.success(updated, "Country updated successfully", request.getRequestURI())
        );
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete country by ID", description = "Deletes a country if no states are linked and evicts country caches via @CacheEvict.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Country deleted successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Country not found",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Country has associated states",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            )
    })
    public ResponseEntity<ApiResponse<Void>> deleteCountry(
            @Parameter(description = "Country ID", example = "1")
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        countryService.deleteCountry(id);
        return ResponseEntity.ok(
                ApiResponse.success("Country deleted successfully", request.getRequestURI())
        );
    }

    @DeleteMapping("/cache")
    @Operation(summary = "Clear all country caches", description = "Evicts all entries in countries and countries_list Redis caches via @CacheEvict.")
    public ResponseEntity<ApiResponse<Void>> clearCountryCache(HttpServletRequest request) {
        countryService.evictAllCountryCaches();
        return ResponseEntity.ok(
                ApiResponse.success("Country caches cleared successfully", request.getRequestURI())
        );
    }
}
