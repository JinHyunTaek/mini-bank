package com.ht.mini_bank.interest.mapper;

import com.ht.mini_bank.interest.domain.AccrualTarget;
import com.ht.mini_bank.interest.domain.InterestAccrual;
import com.ht.mini_bank.interest.domain.UnpaidInterest;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** interest_accrual(일별 적립) 테이블 조회·저장. 적립 대상 계좌를 찾는 쿼리도 여기 있다. */
@Mapper
public interface InterestAccrualMapper {
    List<AccrualTarget> findTargets(
            @Param("accrualDate") LocalDate accrualDate,
            @Param("closedAtUtc") LocalDateTime closedAtUtc);

    void insert(InterestAccrual accrual);

    List<InterestAccrual> findByAccountId(@Param("accountId") long accountId);

    UnpaidInterest sumUnpaid(
            @Param("accountId") long accountId, @Param("accruedThrough") LocalDate accruedThrough);

    int markPaid(
            @Param("accountId") long accountId,
            @Param("accruedThrough") LocalDate accruedThrough,
            @Param("paymentId") long paymentId);
}
