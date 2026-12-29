package com.ht.mini_bank.accounts.domain;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Account {

    private Long accountId;

    private String accountNo;

    private String owner;

    private AccountStatus status;

    private LocalDateTime createdAt;

    private long balance;

    private ProductType productType;

    public static Account open(String accountNo, String owner) {
        return open(accountNo, owner, ProductType.NORMAL);
    }

    public static Account open(String accountNo, String owner, ProductType productType) {
        Account account = new Account();
        account.accountNo = accountNo;
        account.owner = owner;
        account.status = AccountStatus.ACTIVE;
        account.balance = 0L;
        account.productType = productType;
        return account;
    }

    public void close() {
        this.status = AccountStatus.CLOSED;
    }
}
