package com.example.usermanagement.dto.request;

import com.example.usermanagement.enums.Gender;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Request payload for partial updates (PATCH) on an existing user.
 * Null fields are ignored and left unchanged.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Request DTO for partially updating user fields (null fields are ignored)")
public class UserPatchRequestDto {

    @Schema(description = "Updated full name", example = "Aarav Verma")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    @Pattern(regexp = ".*\\S.*", message = "Name must not be blank")
    private String name;

    @Schema(description = "Updated age", example = "29", minimum = "1", maximum = "120")
    @Min(value = 1, message = "Age must be at least 1")
    @Max(value = 120, message = "Age must not exceed 120")
    private Integer age;

    @Schema(description = "Updated residential address", example = "42 MG Road, Pune")
    @Size(max = 255, message = "Address must not exceed 255 characters")
    @Pattern(regexp = ".*\\S.*", message = "Address must not be blank")
    private String address;

    @Schema(description = "Updated 10-digit mobile number starting with 6-9", example = "9123456789")
    @Pattern(regexp = "^[6-9]\\d{9}$", message = "Mobile number must be a valid 10-digit number starting with 6-9")
    private String mobileNumber;

    @Schema(description = "Updated unique email address", example = "aarav.verma@example.com")
    @Email(message = "Email must be a valid email address")
    @Size(max = 150, message = "Email must not exceed 150 characters")
    @Pattern(regexp = ".*\\S.*", message = "Email must not be blank")
    private String email;

    @Schema(
            description = "Updated password (min 8 chars, at least 1 uppercase, 1 lowercase, 1 digit, and 1 special character)",
            example = "NewSecure@456"
    )
    @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9\\s]).{8,100}$",
            message = "Password must be 8-100 characters and include at least 1 uppercase letter, 1 lowercase letter, 1 digit, and 1 special character"
    )
    private String password;

    @Schema(description = "Updated gender", example = "MALE")
    private Gender gender;

    @Schema(description = "Updated list of hobbies", example = "[\"Hiking\", \"Chess\"]")
    @Size(min = 1, message = "Hobbies list, when provided, must contain at least one hobby")
    private List<@NotBlank(message = "Hobby must not be blank") @Size(max = 100, message = "Hobby must not exceed 100 characters") String> hobbies;
}
