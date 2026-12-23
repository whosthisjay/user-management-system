package com.example.usermanagement.controller;

import com.example.usermanagement.config.OpenApiConfig;
import com.example.usermanagement.dto.request.StateRequestDto;
import com.example.usermanagement.dto.response.ApiResponse;
import com.example.usermanagement.dto.response.ErrorDetails;
import com.example.usermanagement.dto.response.StateResponseDto;
import com.example.usermanagement.service.StateService;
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
 * REST controller for State master CRUD operations backed by Redis caching.
 */
@RestController
@RequestMapping("/api/v1/states")
@RequiredArgsConstructor
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
@Tag(name = "State Master", description = "Redis-cached master endpoints for managing states")
public class StateController {

    private final StateService stateService;

    @PostMapping
    @Operation(summary = "Create a state", description = "Creates a new state under a country, populates Redis via @CachePut, and evicts the state list cache.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "State created successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Validation error or malformed JSON",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Parent country not found",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Duplicate state name or code within country",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            )
    })
    public ResponseEntity<ApiResponse<StateResponseDto>> createState(
            @Valid @RequestBody StateRequestDto requestDto,
            HttpServletRequest request
    ) {
        StateResponseDto created = stateService.createState(requestDto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();

        return ResponseEntity.created(location)
                .body(ApiResponse.success(created, "State created successfully", request.getRequestURI()));
    }

    @GetMapping
    @Operation(summary = "List all states", description = "Retrieves all states ordered by name (cached via @Cacheable).")
    public ResponseEntity<ApiResponse<List<StateResponseDto>>> getAllStates(
            @Parameter(description = "Optional active status filter (true/false)")
            @RequestParam(required = false) Boolean activeOnly,
            HttpServletRequest request
    ) {
        List<StateResponseDto> states = stateService.getAllStates(activeOnly);
        return ResponseEntity.ok(
                ApiResponse.success(states, "States retrieved successfully", request.getRequestURI())
        );
    }

    @GetMapping("/country/{countryId}")
    @Operation(summary = "List states by country ID", description = "Retrieves all states belonging to a country (cached via @Cacheable).")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "States retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Country not found",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            )
    })
    public ResponseEntity<ApiResponse<List<StateResponseDto>>> getStatesByCountryId(
            @Parameter(description = "Country ID", example = "1")
            @PathVariable Long countryId,
            @Parameter(description = "Optional active status filter (true/false)")
            @RequestParam(required = false) Boolean activeOnly,
            HttpServletRequest request
    ) {
        List<StateResponseDto> states = stateService.getStatesByCountryId(countryId, activeOnly);
        return ResponseEntity.ok(
                ApiResponse.success(states, "States retrieved successfully", request.getRequestURI())
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get state by ID", description = "Retrieves a single state by ID (cached via @Cacheable).")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "State retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "State not found",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            )
    })
    public ResponseEntity<ApiResponse<StateResponseDto>> getStateById(
            @Parameter(description = "State ID", example = "1")
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        StateResponseDto state = stateService.getStateById(id);
        return ResponseEntity.ok(
                ApiResponse.success(state, "State retrieved successfully", request.getRequestURI())
        );
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update state by ID", description = "Updates a state, refreshes its cache entry via @CachePut, and evicts the state list cache.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "State updated successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "State or parent country not found",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Duplicate state name or code within country",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            )
    })
    public ResponseEntity<ApiResponse<StateResponseDto>> updateState(
            @Parameter(description = "State ID", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody StateRequestDto requestDto,
            HttpServletRequest request
    ) {
        StateResponseDto updated = stateService.updateState(id, requestDto);
        return ResponseEntity.ok(
                ApiResponse.success(updated, "State updated successfully", request.getRequestURI())
        );
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete state by ID", description = "Deletes a state and evicts state caches via @CacheEvict.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "State deleted successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "State not found",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            )
    })
    public ResponseEntity<ApiResponse<Void>> deleteState(
            @Parameter(description = "State ID", example = "1")
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        stateService.deleteState(id);
        return ResponseEntity.ok(
                ApiResponse.success("State deleted successfully", request.getRequestURI())
        );
    }

    @DeleteMapping("/cache")
    @Operation(summary = "Clear all state caches", description = "Evicts all entries in states and states_list caches via @CacheEvict.")
    public ResponseEntity<ApiResponse<Void>> clearStateCache(HttpServletRequest request) {
        stateService.evictAllStateCaches();
        return ResponseEntity.ok(
                ApiResponse.success("State caches cleared successfully", request.getRequestURI())
        );
    }
}
