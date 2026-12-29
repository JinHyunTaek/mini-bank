package com.ht.mini_bank.interest;

import static org.assertj.core.api.Assertions.assertThat;

import com.ht.mini_bank.interest.domain.InterestPayout;
import com.ht.mini_bank.interest.service.InterestCalculator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

/** 이자와 세금 계산을 손으로 계산한 값과 비교한다. */
class InterestCalculatorTest {

    @ParameterizedTest(name = "잔액 {0}원 → {1}")
    @CsvSource({
        "0,          0",
        "1,          0.03",
        "1000000,    30000",
        "50000000,   1500000",
        "50000001,   1500000.01",
        "60000000,   1600000",
    })
    void 잔액별_연이율_금액이_손으로_계산한_값과_같다(long balance, BigDecimal expected) {
        assertThat(InterestCalculator.annualInterest(balance)).isEqualByComparingTo(expected);
    }

    @Test
    void 세금은_각각_원_미만을_버린다() {
        assertThat(InterestCalculator.payout(new BigDecimal("49600000")))
                .isEqualTo(new InterestPayout(135_890, 19_024, 1_902, 114_964));
    }

    @Test
    void 소득세가_1원_미만이면_세금이_없다() {
        assertThat(InterestCalculator.payout(new BigDecimal("2555")))
                .isEqualTo(new InterestPayout(7, 0, 0, 7));
    }

    @Test
    void 지방소득세가_1원_미만이면_0원이다() {
        assertThat(InterestCalculator.payout(new BigDecimal("2920")))
                .isEqualTo(new InterestPayout(8, 1, 0, 7));
    }

    @Test
    void 합계가_1원_미만이면_모두_0원이다() {
        assertThat(InterestCalculator.payout(new BigDecimal("300")))
                .isEqualTo(new InterestPayout(0, 0, 0, 0));
    }

    @Test
    void 잔액_6천만원의_하루_이자는_세전_4383원이다() {
        assertThat(InterestCalculator.payout(new BigDecimal("1600000")))
                .isEqualTo(new InterestPayout(4_383, 613, 61, 3_709));
    }

    @Test
    void 합계가_정확히_3원이면_1원도_모자라지_않는다() {
        // 잔액 1,500원, 1,500원, 33,500원인 3일: 45 + 45 + 1,005 = 1,095
        BigDecimal total =
                InterestCalculator.annualInterest(1_500)
                        .add(InterestCalculator.annualInterest(1_500))
                        .add(InterestCalculator.annualInterest(33_500));

        assertThat(InterestCalculator.payout(total)).isEqualTo(new InterestPayout(3, 0, 0, 3));
    }
}
