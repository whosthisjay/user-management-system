package com.example.usermanagement.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Response DTO representing a state/province master record.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "State master response payload")
public class StateResponseDto {

    @Schema(description = "Unique state identifier", example = "1")
    private Long id;

    @Schema(description = "State name", example = "Karnataka")
    private String name;

    @Schema(description = "State code", example = "KA")
    private String code;

    @Schema(description = "Parent country ID", example = "1")
    private Long countryId;

    @Schema(description = "Parent country name", example = "India")
    private String countryName;

    @Schema(description = "Parent country code", example = "IN")
    private String countryCode;

    @Schema(description = "Active status", example = "true")
    private boolean active;

    @Schema(description = "Creation timestamp")
    private LocalDateTime createdAt;

    @Schema(description = "Last update timestamp")
    private LocalDateTime updatedAt;
}
