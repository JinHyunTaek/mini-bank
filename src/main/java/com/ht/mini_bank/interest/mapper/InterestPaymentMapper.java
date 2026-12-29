package com.ht.mini_bank.interest.mapper;

import com.ht.mini_bank.interest.domain.InterestPayment;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/** interest_payment(지급 기록) 테이블 조회·저장. 지급할 계좌를 찾는 쿼리도 여기 있다. */
@Mapper
public interface InterestPaymentMapper {
    List<String> findPayableAccountNos(@Param("accruedThrough") LocalDate accruedThrough);

    boolean exists(
            @Param("accountId") long accountId, @Param("accruedThrough") LocalDate accruedThrough);

    void insert(InterestPayment payment);

    List<InterestPayment> findByAccountId(@Param("accountId") long accountId);
}
