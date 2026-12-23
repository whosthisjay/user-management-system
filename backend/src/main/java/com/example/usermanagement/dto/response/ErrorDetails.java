package com.example.usermanagement.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Standardized error payload returned by {@link com.example.usermanagement.exception.GlobalExceptionHandler}.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_EMPTY)
@Schema(description = "Structured error response payload")
public class ErrorDetails {

    @Schema(description = "Timestamp when the error occurred")
    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();

    @Schema(description = "HTTP status code", example = "400")
    private int status;

    @Schema(description = "Application-specific error code", example = "VALIDATION_ERROR")
    private String errorCode;

    @Schema(description = "Human-readable error summary", example = "Validation failed for one or more fields")
    private String message;

    @Schema(description = "Request URI path", example = "/api/v1/users")
    private String path;

    @Schema(description = "Field-level validation error details (when applicable)")
    private Map<String, String> validationErrors;
}
