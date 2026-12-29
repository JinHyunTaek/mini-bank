package com.ht.mini_bank.interest.domain;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/** interest_accrual 한 줄: 한 계좌의 하루치 적립. paymentId가 채워지면 지급된 것이다. */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InterestAccrual {

    private Long accrualId;

    // 이자가 쌓이는 계좌(account.account_id)
    private Long accountId;

    // 어느 날짜의 이자인지. 배치 실행일이 아니라 그 전날이다
    private LocalDate accrualDate;

    // accrualDate가 끝난 시점(한국 시간 자정)의 잔액(원). 이자 계산의 기준
    private long closingBalance;

    // 구간별 잔액 × 연이율(원). 365로 나누기 전 값이라 하루 이자의 365배다
    private BigDecimal annualInterest;

    // 이 적립분을 지급한 기록(interest_payment.payment_id). null이면 미지급
    private Long paymentId;

    public static InterestAccrual of(
            long accountId, LocalDate accrualDate, long closingBalance, BigDecimal annualInterest) {
        InterestAccrual accrual = new InterestAccrual();
        accrual.accountId = accountId;
        accrual.accrualDate = accrualDate;
        accrual.closingBalance = closingBalance;
        accrual.annualInterest = annualInterest;
        return accrual;
    }
}
