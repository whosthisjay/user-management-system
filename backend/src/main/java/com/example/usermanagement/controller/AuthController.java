package com.example.usermanagement.controller;

import com.example.usermanagement.dto.request.AuthRequestDto;
import com.example.usermanagement.dto.request.RefreshTokenRequestDto;
import com.example.usermanagement.dto.request.UserRequestDto;
import com.example.usermanagement.dto.response.ApiResponse;
import com.example.usermanagement.dto.response.AuthResponseDto;
import com.example.usermanagement.dto.response.ErrorDetails;
import com.example.usermanagement.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * Public authentication endpoints for registering users, logging in,
 * refreshing access tokens, and logging out.
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Public endpoints for registration, JWT login, token refresh, and logout")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Register a new user", description = "Creates a new user account and returns access and refresh tokens.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "User registered and tokens issued"),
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
    public ResponseEntity<ApiResponse<AuthResponseDto>> register(
            @Valid @RequestBody UserRequestDto requestDto,
            HttpServletRequest request
    ) {
        AuthResponseDto authResponse = authService.register(requestDto);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/users/{id}")
                .buildAndExpand(authResponse.getUser().getId())
                .toUri();

        return ResponseEntity.created(location)
                .body(ApiResponse.success(authResponse, "User registered successfully", request.getRequestURI()));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user and obtain tokens", description = "Validates email/password credentials and returns an access token and refresh token.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Login successful"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Validation error or malformed JSON",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "401",
                    description = "Invalid email or password",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            )
    })
    public ResponseEntity<ApiResponse<AuthResponseDto>> login(
            @Valid @RequestBody AuthRequestDto requestDto,
            HttpServletRequest request
    ) {
        AuthResponseDto authResponse = authService.login(requestDto);
        return ResponseEntity.ok(
                ApiResponse.success(authResponse, "Login successful", request.getRequestURI())
        );
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token", description = "Validates and rotates the refresh token, returning a new access token and refresh token.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Token refreshed successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Missing or blank refresh token",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "401",
                    description = "Invalid, expired, or revoked refresh token",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            )
    })
    public ResponseEntity<ApiResponse<AuthResponseDto>> refreshToken(
            @Valid @RequestBody RefreshTokenRequestDto requestDto,
            HttpServletRequest request
    ) {
        AuthResponseDto authResponse = authService.refreshToken(requestDto);
        return ResponseEntity.ok(
                ApiResponse.success(authResponse, "Token refreshed successfully", request.getRequestURI())
        );
    }

    @PostMapping("/logout")
    @Operation(summary = "Logout and revoke refresh token", description = "Revokes the supplied refresh token so it can no longer be used to obtain access tokens.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Logged out successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "401",
                    description = "Invalid refresh token",
                    content = @Content(schema = @Schema(implementation = ErrorDetails.class))
            )
    })
    public ResponseEntity<ApiResponse<Void>> logout(
            @Valid @RequestBody RefreshTokenRequestDto requestDto,
            HttpServletRequest request
    ) {
        authService.logout(requestDto);
        return ResponseEntity.ok(
                ApiResponse.success("Logged out successfully", request.getRequestURI())
        );
    }
}
