package com.ht.mini_bank.accounts.error;

import com.ht.mini_bank.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@RequiredArgsConstructor
public enum AccountErrorCode implements ErrorCode {
    ACCOUNT_NOT_FOUND(HttpStatus.NOT_FOUND, "No such account"),
    ACCOUNT_NOT_ACTIVE(HttpStatus.NOT_FOUND, "Account not active"),
    BALANCE_INSUFFICIENT(HttpStatus.BAD_REQUEST, "Balance insufficient"),
    SAME_ACCOUNT_TRANSFER(HttpStatus.BAD_REQUEST, "Same account transfer");

    private final HttpStatus status;
    private final String message;

    @Override public HttpStatus status() { return status; }

    @Override public String message() { return message; }

}
