package com.ht.mini_bank.interest.domain;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/** interest_payment 한 줄: 한 계좌에 이자를 한 번 지급한 기록(세전, 세금, 세후). */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InterestPayment {

    private Long paymentId;

    // 이자를 받은 계좌(account.account_id)
    private Long accountId;

    // 이 날짜까지의 미지급 적립분을 지급했다. 월 지급에서는 지난달 말일. 계좌마다 날짜당 한 번만 지급된다
    private LocalDate accruedThrough;

    // 세전 이자(원). 적립분 합계 ÷ 365에서 원 미만을 버린 값
    private long grossAmount;

    // 소득세(원). 세전 이자의 14%, 원 미만 버림
    private long incomeTax;

    // 지방소득세(원). 소득세의 10%, 원 미만 버림
    private long localIncomeTax;

    // 세후 이자(원) = 세전 − 소득세 − 지방소득세. 실제 입금액이며 0이면 입금하지 않는다
    private long netAmount;

    public static InterestPayment of(
            long accountId, LocalDate accruedThrough, InterestPayout payout) {
        InterestPayment payment = new InterestPayment();
        payment.accountId = accountId;
        payment.accruedThrough = accruedThrough;
        payment.grossAmount = payout.gross();
        payment.incomeTax = payout.incomeTax();
        payment.localIncomeTax = payout.localIncomeTax();
        payment.netAmount = payout.net();
        return payment;
    }
}
