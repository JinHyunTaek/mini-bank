package com.ht.mini_bank.global.exception;

import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;

public record ErrorResponse(
        String message,
        HttpStatus status,
        LocalDateTime timestamp
) {
}
