package com.ht.mini_bank.interest.batch;

import lombok.RequiredArgsConstructor;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;

/** 정해진 시각에 적립·지급 배치를 부른다. 날짜만 계산하고 실제 일은 InterestAccrualBatch와 InterestPaymentBatch가 한다. */
@Component
@RequiredArgsConstructor
public class InterestScheduler {

    private static final String SEOUL = "Asia/Seoul";

    private final InterestAccrualBatch interestAccrualBatch;
    private final InterestPaymentBatch interestPaymentBatch;
    private final Clock clock;

    @Scheduled(cron = "0 10 0 * * *", zone = SEOUL)
    public void accrueYesterday() {
        interestAccrualBatch.accrue(today().minusDays(1));
    }

    /** 지난달 말일분이 00:10에 적립된 뒤 실행한다. */
    @Scheduled(cron = "0 0 1 1 * *", zone = SEOUL)
    public void payLastMonth() {
        interestPaymentBatch.pay(YearMonth.from(today()).minusMonths(1));
    }

    private LocalDate today() {
        return LocalDate.now(clock.withZone(ZoneId.of(SEOUL)));
    }
}
