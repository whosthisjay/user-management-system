package com.example.usermanagement.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Request payload for creating or updating a {@link com.example.usermanagement.entity.State}.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Request DTO for creating or updating a state master record")
public class StateRequestDto {

    @Schema(description = "State or province name", example = "Karnataka")
    @NotBlank(message = "State name is required")
    @Size(min = 2, max = 100, message = "State name must be between 2 and 100 characters")
    private String name;

    @Schema(description = "State code", example = "KA")
    @NotBlank(message = "State code is required")
    @Pattern(regexp = "^[A-Za-z0-9-]{2,10}$", message = "State code must be 2 to 10 alphanumeric characters")
    private String code;

    @Schema(description = "Parent country ID", example = "1")
    @NotNull(message = "Country ID is required")
    @Positive(message = "Country ID must be a positive number")
    private Long countryId;

    @Schema(description = "Whether the state is active", example = "true")
    @Builder.Default
    private Boolean active = Boolean.TRUE;
}
