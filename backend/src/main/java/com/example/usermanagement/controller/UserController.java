package com.example.usermanagement.controller;

import com.example.usermanagement.config.OpenApiConfig;
import com.example.usermanagement.dto.request.UserPatchRequestDto;
import com.example.usermanagement.dto.request.UserRequestDto;
import com.example.usermanagement.dto.response.ApiResponse;
import com.example.usermanagement.dto.response.ErrorDetails;
import com.example.usermanagement.dto.response.PagedResponse;
import com.example.usermanagement.dto.response.UserResponseDto;
import com.example.usermanagement.service.UserService;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * REST controller exposing CRUD, pagination, sorting, and search endpoints for users.
 */
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
@Tag(name = "User Management", description = "JWT-protected endpoints for registering, querying, updating, and deleting users")
public class UserController {

    private final UserService userService;

    @PostMapping
    @Operation(summary = "Register a new user", description = "Creates a new user account, hashes the password, and returns the created profile with a Location header.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "User registered successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Validation error or malformed JSON",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Duplicate email or mobile number",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            )
    })
    public ResponseEntity<ApiResponse<UserResponseDto>> createUser(
            @Valid @RequestBody UserRequestDto requestDto,
            HttpServletRequest request
    ) {
        UserResponseDto createdUser = userService.createUser(requestDto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(createdUser.getId())
                .toUri();

        return ResponseEntity.created(location)
                .body(ApiResponse.success(createdUser, "User registered successfully", request.getRequestURI()));
    }

    @GetMapping
    @Operation(summary = "Get paginated and sorted users", description = "Retrieves users with pagination, sorting, and optional case-insensitive search by name or email.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Users retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid pagination or sorting parameters",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            )
    })
    public ResponseEntity<ApiResponse<PagedResponse<UserResponseDto>>> getAllUsers(
            @Parameter(description = "Zero-based page number", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page (1-100)", example = "10")
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Field to sort by", example = "id")
            @RequestParam(defaultValue = "id") String sortBy,
            @Parameter(description = "Sort direction (asc or desc)", example = "asc")
            @RequestParam(defaultValue = "asc") String sortDir,
            @Parameter(description = "Optional search term matched against name or email", example = "aarav")
            @RequestParam(required = false) String search,
            HttpServletRequest request
    ) {
        PagedResponse<UserResponseDto> pagedUsers = userService.getAllUsers(page, size, sortBy, sortDir, search);
        return ResponseEntity.ok(
                ApiResponse.success(pagedUsers, "Users retrieved successfully", request.getRequestURI())
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get user by ID", description = "Retrieves a single user profile by its unique identifier.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "User retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "User not found",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            )
    })
    public ResponseEntity<ApiResponse<UserResponseDto>> getUserById(
            @Parameter(description = "User ID", example = "1")
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        UserResponseDto user = userService.getUserById(id);
        return ResponseEntity.ok(
                ApiResponse.success(user, "User retrieved successfully", request.getRequestURI())
        );
    }

    @PutMapping("/{id}")
    @Operation(summary = "Full update of user by ID", description = "Replaces all fields of an existing user profile.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "User updated successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Validation error or malformed JSON",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "User not found",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Duplicate email or mobile number",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            )
    })
    public ResponseEntity<ApiResponse<UserResponseDto>> updateUser(
            @Parameter(description = "User ID", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody UserRequestDto requestDto,
            HttpServletRequest request
    ) {
        UserResponseDto updatedUser = userService.updateUser(id, requestDto);
        return ResponseEntity.ok(
                ApiResponse.success(updatedUser, "User updated successfully", request.getRequestURI())
        );
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Partial update of user fields", description = "Updates only the non-null fields supplied in the request body.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "User partially updated successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Validation error or malformed JSON",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "User not found",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Duplicate email or mobile number",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            )
    })
    public ResponseEntity<ApiResponse<UserResponseDto>> patchUser(
            @Parameter(description = "User ID", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody UserPatchRequestDto patchDto,
            HttpServletRequest request
    ) {
        UserResponseDto updatedUser = userService.patchUser(id, patchDto);
        return ResponseEntity.ok(
                ApiResponse.success(updatedUser, "User partially updated successfully", request.getRequestURI())
        );
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete user by ID", description = "Deletes an existing user account and returns a confirmation message.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "User deleted successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "User not found",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            )
    })
    public ResponseEntity<ApiResponse<Void>> deleteUser(
            @Parameter(description = "User ID", example = "1")
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        userService.deleteUser(id);
        return ResponseEntity.ok(
                ApiResponse.success("User deleted successfully", request.getRequestURI())
        );
    }
}
