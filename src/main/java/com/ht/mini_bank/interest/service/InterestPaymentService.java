package com.ht.mini_bank.interest.service;

import static com.ht.mini_bank.accounts.error.AccountErrorCode.ACCOUNT_NOT_FOUND;

import com.ht.mini_bank.accounts.domain.Account;
import com.ht.mini_bank.accounts.domain.AccountStatus;
import com.ht.mini_bank.accounts.domain.AccountTx;
import com.ht.mini_bank.accounts.mapper.AccountMapper;
import com.ht.mini_bank.accounts.mapper.AccountTxMapper;
import com.ht.mini_bank.global.exception.BusinessException;
import com.ht.mini_bank.interest.domain.InterestPayment;
import com.ht.mini_bank.interest.domain.InterestPayout;
import com.ht.mini_bank.interest.domain.UnpaidInterest;
import com.ht.mini_bank.interest.mapper.InterestAccrualMapper;
import com.ht.mini_bank.interest.mapper.InterestPaymentMapper;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/** 계좌 하나에 밀린 이자를 지급한다. 적립분 합산, 세금 계산, 지급 기록, 입금, 거래 기록을 한 트랜잭션으로 처리한다. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InterestPaymentService {

    private final AccountMapper accountMapper;
    private final AccountTxMapper accountTxMapper;
    private final InterestAccrualMapper interestAccrualMapper;
    private final InterestPaymentMapper interestPaymentMapper;

    /** accruedThrough까지의 미지급 적립분을 지급한다. 비활성이거나 이미 지급한 기간이면 아무것도 하지 않는다. */
    @Transactional
    public void payAccount(String accountNo, LocalDate accruedThrough) {
        Account account =
                accountMapper
                        .findByAccountNoForUpdate(accountNo)
                        .orElseThrow(() -> new BusinessException(ACCOUNT_NOT_FOUND));
        long accountId = account.getAccountId();
        if (account.getStatus() != AccountStatus.ACTIVE
                || interestPaymentMapper.exists(accountId, accruedThrough)) {
            return;
        }
        UnpaidInterest unpaid = interestAccrualMapper.sumUnpaid(accountId, accruedThrough);
        if (unpaid.count() == 0) {
            return;
        }

        InterestPayout payout = InterestCalculator.payout(unpaid.annualInterestTotal());
        InterestPayment payment = InterestPayment.of(accountId, accruedThrough, payout);
        interestPaymentMapper.insert(payment);
        int marked =
                interestAccrualMapper.markPaid(accountId, accruedThrough, payment.getPaymentId());
        // 적립은 계좌를 잠그지 않으므로, 합산 뒤에 끼어든 적립분이 합계 없이 지급 처리되는 것을 막는다
        if (marked != unpaid.count()) {
            throw new IllegalStateException(
                    "합산한 적립분 " + unpaid.count() + "건과 지급 처리한 " + marked + "건이 다름");
        }

        if (payout.net() > 0) {
            accountMapper.plusBalance(accountNo, payout.net());
            accountTxMapper.insert(AccountTx.interest(account, payout.net()));
        }
    }
}
