package com.example.usermanagement.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Supported gender values for user profiles.
 */
@Schema(description = "User gender options")
public enum Gender {
    MALE,
    FEMALE,
    OTHER
}
