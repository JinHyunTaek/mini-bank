package com.ht.mini_bank.accounts.dto;

import com.ht.mini_bank.accounts.domain.Account;
import com.ht.mini_bank.accounts.domain.AccountStatus;
import lombok.Builder;

import java.time.LocalDateTime;

@Builder
public record AccountDetail(
        String accountNo,
        String owner,
        AccountStatus status,
        long balance,
        LocalDateTime createdAt
) {
    public static AccountDetail of(Account account){
        return AccountDetail.builder()
                .accountNo(account.getAccountNo())
                .owner(account.getOwner())
                .status(account.getStatus())
                .balance(account.getBalance())
                .createdAt(account.getCreatedAt())
                .build();
    }
}
