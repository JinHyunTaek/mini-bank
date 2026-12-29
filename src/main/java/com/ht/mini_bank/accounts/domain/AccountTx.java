package com.ht.mini_bank.accounts.domain;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AccountTx {

    private Long transactionId;

    private Long accountId;

    private TxType txType;

    private long amount;

    private LocalDateTime createdAt;

    private Long counterpartAccountId; // nullable

    private Long transferNo; // nullable

    public static AccountTx deposit(Account account, long amount) {
        AccountTx accountTx = create(account, amount);
        accountTx.txType = TxType.DEPOSIT;
        return accountTx;
    }

    public static AccountTx transfer(
            Account account, long amount, long counterpartAccountId, long transferNo) {
        AccountTx accountTx = create(account, amount);
        accountTx.txType = TxType.TRANSFER;
        accountTx.counterpartAccountId = counterpartAccountId;
        accountTx.transferNo = transferNo;
        return accountTx;
    }

    public static AccountTx interest(Account account, long amount) {
        AccountTx accountTx = create(account, amount);
        accountTx.txType = TxType.INTEREST;
        return accountTx;
    }

    private static AccountTx create(Account account, long amount) {
        AccountTx accountTx = new AccountTx();
        accountTx.accountId = account.getAccountId();
        accountTx.amount = amount;
        return accountTx;
    }
}
