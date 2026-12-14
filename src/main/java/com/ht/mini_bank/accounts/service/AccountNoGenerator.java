package com.ht.mini_bank.accounts.service;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class AccountNoGenerator {

    private static final int accountNoLength = 20;
    private static final String accountNoPrefix = "100";
    private final SecureRandom random = new SecureRandom();

    public String generateAccountNo() {
        StringBuilder sb = new StringBuilder();
        int bound = 10;
        for (int i = 0; i < accountNoLength - accountNoPrefix.length(); i++) {
            sb.append(random.nextInt(bound));
        }
        return accountNoPrefix + sb;
    }
}