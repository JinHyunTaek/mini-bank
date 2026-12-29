package com.ht.mini_bank.interest.domain;

/** 적립할 계좌와 그날 마감 잔액. findTargets 쿼리의 결과를 담는다. */
public record AccrualTarget(
        // 적립할 계좌(account.account_id)
        long accountId,
        // 적립할 날짜가 끝난 시점의 잔액(원). 거래 금액의 합
        long closingBalance) {}
