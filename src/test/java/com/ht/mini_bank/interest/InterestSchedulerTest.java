package com.ht.mini_bank.interest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import com.ht.mini_bank.interest.batch.InterestAccrualBatch;
import com.ht.mini_bank.interest.batch.InterestPaymentBatch;
import com.ht.mini_bank.interest.batch.InterestScheduler;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;

/** 스케줄러의 실행 시각과 넘기는 날짜를 검사한다. */
@ExtendWith(MockitoExtension.class)
class InterestSchedulerTest {

    @Mock InterestAccrualBatch interestAccrualBatch;
    @Mock InterestPaymentBatch interestPaymentBatch;

    @Test
    void 적립_배치는_한국_시간_기준_전날로_호출한다() {
        // 한국 시간 2026-02-01 00:10
        스케줄러("2026-01-31T15:10:00Z").accrueYesterday();

        verify(interestAccrualBatch).accrue(LocalDate.of(2026, 1, 31));
    }

    @Test
    void 지급_배치는_한국_시간_기준_지난달로_호출한다() {
        // 한국 시간 2026-01-01 01:00
        스케줄러("2025-12-31T16:00:00Z").payLastMonth();

        verify(interestPaymentBatch).pay(YearMonth.of(2025, 12));
    }

    @Test
    void 실행_시각은_한국_시간_매일_00시_10분과_매월_1일_01시이다() throws Exception {
        실행_시각("accrueYesterday", "0 10 0 * * *");
        실행_시각("payLastMonth", "0 0 1 1 * *");
    }

    private void 실행_시각(String method, String cron) throws Exception {
        Scheduled scheduled =
                InterestScheduler.class.getMethod(method).getAnnotation(Scheduled.class);
        assertThat(scheduled).isNotNull();
        assertThat(scheduled.cron()).isEqualTo(cron);
        assertThat(scheduled.zone()).isEqualTo("Asia/Seoul");
    }

    private InterestScheduler 스케줄러(String now) {
        Clock clock = Clock.fixed(Instant.parse(now), ZoneOffset.UTC);
        return new InterestScheduler(interestAccrualBatch, interestPaymentBatch, clock);
    }
}
