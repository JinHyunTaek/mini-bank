package com.ht.mini_bank.accounts.service;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class AccountNoGenerator {

    private static final int ACCOUNT_NO_LENGTH = 20;
    private static final String ACCOUNT_NO_PREFIX = "100";
    private final SecureRandom random = new SecureRandom();

    public String generateAccountNo() {
        StringBuilder sb = new StringBuilder();
        int bound = 10;
        for (int i = 0; i < ACCOUNT_NO_LENGTH - ACCOUNT_NO_PREFIX.length(); i++) {
            sb.append(random.nextInt(bound));
        }
        return ACCOUNT_NO_PREFIX + sb;
    }
}