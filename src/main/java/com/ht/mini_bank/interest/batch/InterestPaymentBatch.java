package com.ht.mini_bank.interest.batch;

import com.ht.mini_bank.interest.mapper.InterestPaymentMapper;
import com.ht.mini_bank.interest.service.InterestPaymentService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.YearMonth;

/** 월 지급 배치. 지급할 계좌를 찾아 하나씩 InterestPaymentService에 맡긴다. 계좌마다 트랜잭션이 따로라서 한 계좌가 실패해도 나머지는 지급된다. */
@Slf4j
@Component
@RequiredArgsConstructor
public class InterestPaymentBatch {

    private final InterestPaymentMapper interestPaymentMapper;
    private final InterestPaymentService interestPaymentService;

    /** month 말일까지의 미지급 적립분을 계좌마다 별도 트랜잭션으로 지급한다. */
    public void pay(YearMonth month) {
        LocalDate accruedThrough = month.atEndOfMonth();
        for (String accountNo : interestPaymentMapper.findPayableAccountNos(accruedThrough)) {
            try {
                interestPaymentService.payAccount(accountNo, accruedThrough);
            } catch (RuntimeException e) {
                log.error("이자 지급 실패: accountNo={}, month={}", accountNo, month, e);
            }
        }
    }
}
