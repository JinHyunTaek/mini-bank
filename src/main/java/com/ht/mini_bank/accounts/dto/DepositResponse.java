package com.ht.mini_bank.accounts.dto;

import com.ht.mini_bank.accounts.domain.Account;
import com.ht.mini_bank.accounts.domain.AccountTx;

public record DepositResponse(
        String accountNo,
        long amount,
        long transactionId
) {
    public static DepositResponse of(String accountNo, AccountTx tx){
        return new DepositResponse(
                accountNo,
                tx.getAmount(),
                tx.getTransactionId());
    }
}
