package com.ht.mini_bank.interest.domain;

import java.math.BigDecimal;

/** 한 계좌의 미지급 적립분 건수와 합계. 합계는 365로 나누기 전 값이다. */
public record UnpaidInterest(
        // 미지급 적립분 건수(= 일수). 0이면 지급할 것이 없다
        int count,
        // annualInterest의 합계(원). 365로 나눠야 실제 이자가 된다
        BigDecimal annualInterestTotal) {}
