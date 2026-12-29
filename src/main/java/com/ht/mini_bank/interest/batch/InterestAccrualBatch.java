package com.ht.mini_bank.interest.batch;

import com.ht.mini_bank.interest.domain.AccrualTarget;
import com.ht.mini_bank.interest.mapper.InterestAccrualMapper;
import com.ht.mini_bank.interest.service.InterestAccrualService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** 일별 적립 배치. 대상 계좌를 찾아 하나씩 InterestAccrualService에 맡긴다. 계좌마다 트랜잭션이 따로라서 한 계좌가 실패해도 나머지는 적립된다. */
@Slf4j
@Component
@RequiredArgsConstructor
public class InterestAccrualBatch {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final InterestAccrualMapper interestAccrualMapper;
    private final InterestAccrualService interestAccrualService;

    /** date의 마감 잔액으로 이자를 적립한다. 이미 적립된 계좌는 건너뛴다. */
    public void accrue(LocalDate date) {
        for (AccrualTarget target : interestAccrualMapper.findTargets(date, closedAtUtc(date))) {
            try {
                interestAccrualService.accrueAccount(target, date);
            } catch (RuntimeException e) {
                log.error("이자 적립 실패: accountId={}, date={}", target.accountId(), date, e);
            }
        }
    }

    /** created_at은 UTC로 저장되므로 한국 시간 다음 날 00:00을 UTC로 바꾼다. */
    private static LocalDateTime closedAtUtc(LocalDate date) {
        return date.plusDays(1)
                .atStartOfDay(SEOUL)
                .withZoneSameInstant(ZoneOffset.UTC)
                .toLocalDateTime();
    }
}
