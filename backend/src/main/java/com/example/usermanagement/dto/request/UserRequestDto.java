package com.example.usermanagement.dto.request;

import com.example.usermanagement.enums.Gender;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Request payload for creating or fully updating a user.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Request DTO for creating or fully replacing a user")
public class UserRequestDto {

    @Schema(description = "Full name of the user", example = "Aarav Sharma")
    @NotBlank(message = "Name is required")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;

    @Schema(description = "Age of the user", example = "28", minimum = "1", maximum = "120")
    @NotNull(message = "Age is required")
    @Min(value = 1, message = "Age must be at least 1")
    @Max(value = 120, message = "Age must not exceed 120")
    private Integer age;

    @Schema(description = "Residential address", example = "221B Baker Street, Bengaluru")
    @NotBlank(message = "Address is required")
    @Size(max = 255, message = "Address must not exceed 255 characters")
    private String address;

    @Schema(description = "10-digit Indian mobile number starting with 6-9", example = "9876543210")
    @NotBlank(message = "Mobile number is required")
    @Pattern(regexp = "^[6-9]\\d{9}$", message = "Mobile number must be a valid 10-digit number starting with 6-9")
    private String mobileNumber;

    @Schema(description = "Unique email address", example = "aarav.sharma@example.com")
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid email address")
    @Size(max = 150, message = "Email must not exceed 150 characters")
    private String email;

    @Schema(
            description = "Password (min 8 chars, at least 1 uppercase, 1 lowercase, 1 digit, and 1 special character)",
            example = "Secure@123"
    )
    @NotBlank(message = "Password is required")
    @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9\\s]).{8,100}$",
            message = "Password must be 8-100 characters and include at least 1 uppercase letter, 1 lowercase letter, 1 digit, and 1 special character"
    )
    private String password;

    @Schema(description = "Gender of the user", example = "MALE")
    @NotNull(message = "Gender is required")
    private Gender gender;

    @Schema(description = "List of user hobbies", example = "[\"Reading\", \"Cycling\", \"Photography\"]")
    @NotEmpty(message = "At least one hobby is required")
    private List<@NotBlank(message = "Hobby must not be blank") @Size(max = 100, message = "Hobby must not exceed 100 characters") String> hobbies;
}
