package com.ht.mini_bank.interest.service;

import com.ht.mini_bank.interest.domain.InterestPayout;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** 이자와 세금 계산식만 모은 클래스. DB나 스프링을 쓰지 않는다. 규칙은 docs/parking-interest.md */
public final class InterestCalculator {

    private static final long TIER_LIMIT = 50_000_000L;
    private static final BigDecimal BASE_RATE = new BigDecimal("0.03");
    private static final BigDecimal EXCESS_RATE = new BigDecimal("0.01");
    private static final BigDecimal DAYS_PER_YEAR = BigDecimal.valueOf(365);

    private static final int INCOME_TAX_PERCENT = 14;
    private static final int LOCAL_INCOME_TAX_PERCENT = 10; // 소득세의 10%

    private InterestCalculator() {}

    /** 구간별 잔액 × 연이율. 하루 이자의 365배이며, 소수 둘째 자리에서 끝나 오차가 없다. */
    public static BigDecimal annualInterest(long balance) {
        BigDecimal base = BigDecimal.valueOf(Math.min(balance, TIER_LIMIT));
        BigDecimal excess = BigDecimal.valueOf(Math.max(balance - TIER_LIMIT, 0));
        return base.multiply(BASE_RATE).add(excess.multiply(EXCESS_RATE));
    }

    /** 날마다 저장한 annualInterest의 합계를 365로 한 번만 나눠 원 미만을 버리고, 세금을 뗀다. */
    public static InterestPayout payout(BigDecimal annualInterestTotal) {
        long gross =
                annualInterestTotal.divide(DAYS_PER_YEAR, 0, RoundingMode.DOWN).longValueExact();
        long incomeTax = gross * INCOME_TAX_PERCENT / 100;
        long localIncomeTax = incomeTax * LOCAL_INCOME_TAX_PERCENT / 100;
        return new InterestPayout(
                gross, incomeTax, localIncomeTax, gross - incomeTax - localIncomeTax);
    }
}