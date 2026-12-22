package com.ht.mini_bank.global.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@RestControllerAdvice("com.ht.mini_bank")
public class GlobalExceptionAdvice {

    @ExceptionHandler
    public ResponseEntity<ErrorResponse> handleCustomException(
            BusinessException e
    ) {
        return ResponseEntity
                .status(e.getErrorCode().status())
                .body(new ErrorResponse(
                        ((Enum<?>) e.getErrorCode()).name(),
                        e.getErrorCode().message(),
                        e.getErrorCode().status(),
                        LocalDateTime.now()));
    }

    @ExceptionHandler(exception = MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValidException(
            MethodArgumentNotValidException e
    ) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(
                        ErrorResponse.VALIDATION_FAILED,
                        message,
                        HttpStatus.BAD_REQUEST,
                        LocalDateTime.now()));
    }

    @ExceptionHandler(exception = HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleNotReadable(
            HttpMessageNotReadableException e
    ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(
                        ErrorResponse.INVALID_REQUEST_BODY,
                        "Malformed or unreadable request body",
                        HttpStatus.BAD_REQUEST,
                        LocalDateTime.now()));
    }

}
