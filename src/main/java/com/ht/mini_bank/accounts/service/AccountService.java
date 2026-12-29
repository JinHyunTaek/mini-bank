package com.ht.mini_bank.accounts.service;

import static com.ht.mini_bank.accounts.error.AccountErrorCode.*;

import com.ht.mini_bank.accounts.domain.Account;
import com.ht.mini_bank.accounts.domain.AccountStatus;
import com.ht.mini_bank.accounts.domain.AccountTx;
import com.ht.mini_bank.accounts.dto.*;
import com.ht.mini_bank.accounts.mapper.AccountMapper;
import com.ht.mini_bank.accounts.mapper.AccountTxMapper;
import com.ht.mini_bank.global.exception.BusinessException;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccountService {

    private static final int MAX_ACCOUNT_NO_ATTEMPTS = 3;
    private final AccountMapper accountMapper;
    private final AccountTxMapper accountTxMapper;
    private final AccountNoGenerator accountNoGenerator;

    @Transactional
    public String open(OpenAccountRequest request) {
        for (int i = 0; i < MAX_ACCOUNT_NO_ATTEMPTS; i++) {
            String accountNo = accountNoGenerator.generateAccountNo();
            Account account = Account.open(accountNo, request.owner(), request.productType());
            try {
                accountMapper.insert(account);
                return accountNo;
            } catch (DuplicateKeyException ignored) {
            }
        }
        throw new IllegalStateException("계좌번호 생성" + MAX_ACCOUNT_NO_ATTEMPTS + "회 연속 중복");
    }

    public AccountDetail detail(String accountNo) {
        Account account =
                accountMapper
                        .findByAccountNo(accountNo)
                        .orElseThrow(() -> new BusinessException(ACCOUNT_NOT_FOUND));
        return AccountDetail.of(account);
    }

    @Transactional
    public DepositResponse deposit(String accountNo, DepositRequest request) {
        Account account =
                accountMapper
                        .findByAccountNo(accountNo)
                        .orElseThrow(() -> new BusinessException(ACCOUNT_NOT_FOUND));
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessException(ACCOUNT_NOT_ACTIVE);
        }
        accountMapper.plusBalance(accountNo, request.amount());
        AccountTx accountTx = AccountTx.deposit(account, request.amount());
        accountTxMapper.insert(accountTx);
        return DepositResponse.of(accountNo, accountTx);
    }

    @Transactional
    public void transfer(TransferRequest request) {
        if (request.fromNo().equals(request.toNo())) {
            throw new BusinessException(SAME_ACCOUNT_TRANSFER);
        }
        String first =
                request.fromNo().compareTo(request.toNo()) < 0 ? request.fromNo() : request.toNo();
        String second = first.equals(request.fromNo()) ? request.toNo() : request.fromNo();
        Account firstAccount = lock(first);
        Account secondAccount = lock(second);
        Account from =
                firstAccount.getAccountNo().equals(request.fromNo()) ? firstAccount : secondAccount;
        Account to =
                from.getAccountNo().equals(firstAccount.getAccountNo())
                        ? secondAccount
                        : firstAccount;
        checkTransferAvailability(from, to, request.amount());
        accountMapper.plusBalance(from.getAccountNo(), -request.amount());
        accountMapper.plusBalance(to.getAccountNo(), request.amount());

        long transferNo = accountTxMapper.nextTransferNo();
        accountTxMapper.insert(
                AccountTx.transfer(from, -request.amount(), to.getAccountId(), transferNo));
        accountTxMapper.insert(
                AccountTx.transfer(to, request.amount(), from.getAccountId(), transferNo));
    }

    private void checkTransferAvailability(Account from, Account to, long amount) {
        if (from.getStatus() != AccountStatus.ACTIVE || to.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessException(ACCOUNT_NOT_ACTIVE);
        }
        if (from.getBalance() < amount) {
            throw new BusinessException(BALANCE_INSUFFICIENT);
        }
    }

    private Account lock(String accountNo) {
        return accountMapper
                .findByAccountNoForUpdate(accountNo)
                .orElseThrow(() -> new BusinessException(ACCOUNT_NOT_FOUND));
    }
}
