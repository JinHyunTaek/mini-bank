package com.ht.mini_bank.accounts.error;

import com.ht.mini_bank.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@RequiredArgsConstructor
public enum AccountErrorCode implements ErrorCode {
    ACCOUNT_NOT_FOUND(HttpStatus.NOT_FOUND, "No such account");

    private final HttpStatus status;
    private final String message;

    @Override public HttpStatus status() { return status; }

    @Override public String message() { return message; }

}
