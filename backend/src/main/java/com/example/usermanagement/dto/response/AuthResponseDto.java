package com.example.usermanagement.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Response payload containing the issued JWT access token, refresh token, and user summary.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Authentication response containing access token, refresh token, and user details")
public class AuthResponseDto {

    @Schema(description = "Signed JWT access token")
    private String accessToken;

    @Schema(description = "Opaque refresh token used to obtain a new access token")
    private String refreshToken;

    @Schema(description = "Token type", example = "Bearer")
    @Builder.Default
    private String tokenType = "Bearer";

    @Schema(description = "Access token lifetime in seconds", example = "900")
    private long expiresIn;

    @Schema(description = "Refresh token lifetime in seconds", example = "604800")
    private long refreshExpiresIn;

    @Schema(description = "Authenticated user profile")
    private UserResponseDto user;
}
