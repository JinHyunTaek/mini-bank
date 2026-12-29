package com.ht.mini_bank.interest.service;

import com.ht.mini_bank.interest.domain.AccrualTarget;
import com.ht.mini_bank.interest.domain.InterestAccrual;
import com.ht.mini_bank.interest.mapper.InterestAccrualMapper;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/** 계좌 하나의 하루치 이자를 적립한다. 돈은 움직이지 않고 적립 기록만 남긴다. 전체 계좌를 도는 일은 InterestAccrualBatch가 한다. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InterestAccrualService {

    private final InterestAccrualMapper interestAccrualMapper;

    @Transactional
    public void accrueAccount(AccrualTarget target, LocalDate date) {
        InterestAccrual accrual =
                InterestAccrual.of(
                        target.accountId(),
                        date,
                        target.closingBalance(),
                        InterestCalculator.annualInterest(target.closingBalance()));
        try {
            interestAccrualMapper.insert(accrual);
        } catch (DuplicateKeyException ignored) {
            // 동시에 실행된 다른 배치가 먼저 적립했다
        }
    }
}
