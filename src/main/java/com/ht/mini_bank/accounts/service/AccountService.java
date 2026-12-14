package com.ht.mini_bank.accounts.service;

import com.ht.mini_bank.accounts.domain.Account;
import com.ht.mini_bank.accounts.dto.AccountDetail;
import com.ht.mini_bank.accounts.dto.OpenAccountRequest;
import com.ht.mini_bank.accounts.mapper.AccountMapper;
import com.ht.mini_bank.global.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import static com.ht.mini_bank.accounts.error.AccountErrorCode.ACCOUNT_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class AccountService {

    private static final int MAX_ACCOUNT_NO_ATTEMPTS = 3;
    private final AccountMapper accountMapper;
    private final AccountNoGenerator accountNoGenerator;


    public String open(OpenAccountRequest request) {
        for (int i = 0; i < MAX_ACCOUNT_NO_ATTEMPTS; i++) {
            String accountNo = accountNoGenerator.generateAccountNo();
            Account account = Account.open(accountNo, request.owner());
            try {
                accountMapper.insert(account);
                return accountNo;
            } catch (DuplicateKeyException ignored) {
            }
        }
        throw new IllegalStateException("계좌번호 생성" + MAX_ACCOUNT_NO_ATTEMPTS + "회 연속 중복");
    }

    public AccountDetail detail(String accountNo) {
        Account account = accountMapper.findByAccountNo(accountNo)
                .orElseThrow(() -> new BusinessException(ACCOUNT_NOT_FOUND));
        return AccountDetail.of(account);
    }

}
