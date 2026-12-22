package com.ht.mini_bank.global.exception;

import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;

public record ErrorResponse(
        String errorCode,
        String message,
        HttpStatus status,
        LocalDateTime timestamp
) {
    public static final String VALIDATION_FAILED = "VALIDATION_FAILED";
    public static final String INVALID_REQUEST_BODY = "INVALID_REQUEST_BODY";
}
