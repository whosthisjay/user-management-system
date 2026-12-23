package com.example.usermanagement.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Response DTO representing a country master record.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Country master response payload")
public class CountryResponseDto {

    @Schema(description = "Unique country identifier", example = "1")
    private Long id;

    @Schema(description = "Country name", example = "India")
    private String name;

    @Schema(description = "ISO country code", example = "IN")
    private String code;

    @Schema(description = "International dialing prefix", example = "+91")
    private String phoneCode;

    @Schema(description = "Active status", example = "true")
    private boolean active;

    @Schema(description = "Creation timestamp")
    private LocalDateTime createdAt;

    @Schema(description = "Last update timestamp")
    private LocalDateTime updatedAt;
}
