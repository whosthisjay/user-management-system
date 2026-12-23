package com.example.usermanagement.dto.response;

import com.example.usermanagement.enums.Gender;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO representing a user profile without sensitive credentials.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "User response payload (excludes password)")
public class UserResponseDto {

    @Schema(description = "Unique user identifier", example = "1")
    private Long id;

    @Schema(description = "Full name", example = "Aarav Sharma")
    private String name;

    @Schema(description = "Age", example = "28")
    private Integer age;

    @Schema(description = "Residential address", example = "221B Baker Street, Bengaluru")
    private String address;

    @Schema(description = "10-digit mobile number", example = "9876543210")
    private String mobileNumber;

    @Schema(description = "Email address", example = "aarav.sharma@example.com")
    private String email;

    @Schema(description = "Gender", example = "MALE")
    private Gender gender;

    @Schema(description = "List of hobbies", example = "[\"Reading\", \"Cycling\"]")
    private List<String> hobbies;

    @Schema(description = "Creation timestamp")
    private LocalDateTime createdAt;

    @Schema(description = "Last update timestamp")
    private LocalDateTime updatedAt;
}
