package com.example.usermanagement.exception;

/**
 * Exception thrown when a refresh token is missing, expired, or revoked.
 */
public class InvalidTokenException extends RuntimeException {

    public InvalidTokenException(String message) {
        super(message);
    }
}
