package com.example.usermanagement.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Request payload for creating or updating a {@link com.example.usermanagement.entity.Country}.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Request DTO for creating or updating a country master record")
public class CountryRequestDto {

    @Schema(description = "Country name", example = "India")
    @NotBlank(message = "Country name is required")
    @Size(min = 2, max = 100, message = "Country name must be between 2 and 100 characters")
    private String name;

    @Schema(description = "ISO alpha-2 or alpha-3 country code", example = "IN")
    @NotBlank(message = "Country code is required")
    @Pattern(regexp = "^[A-Za-z]{2,3}$", message = "Country code must be 2 or 3 alphabetic characters")
    private String code;

    @Schema(description = "International dialing prefix", example = "+91")
    @NotBlank(message = "Phone code is required")
    @Pattern(regexp = "^\\+[1-9]\\d{0,4}$", message = "Phone code must start with '+' followed by 1 to 5 digits")
    private String phoneCode;

    @Schema(description = "Whether the country is active", example = "true")
    @Builder.Default
    private Boolean active = Boolean.TRUE;
}
