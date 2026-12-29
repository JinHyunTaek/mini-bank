package com.ht.mini_bank.interest.domain;

/** 이자 계산 결과: 세전, 소득세, 지방소득세, 세후. InterestCalculator가 만들고 InterestPayment에 저장된다. */
public record InterestPayout(
        // 세전 이자(원)
        long gross,
        // 소득세(원)
        long incomeTax,
        // 지방소득세(원)
        long localIncomeTax,
        // 세후 이자(원). 실제 입금액
        long net) {}
