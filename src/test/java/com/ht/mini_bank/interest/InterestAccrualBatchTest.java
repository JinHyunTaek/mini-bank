package com.ht.mini_bank.interest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.ht.mini_bank.interest.batch.InterestAccrualBatch;
import com.ht.mini_bank.interest.domain.AccrualTarget;
import com.ht.mini_bank.interest.mapper.InterestAccrualMapper;
import com.ht.mini_bank.interest.service.InterestAccrualService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

/** 적립 배치가 한 계좌의 실패를 다른 계좌로 번지지 않게 하는지 검사한다. */
@ExtendWith(MockitoExtension.class)
class InterestAccrualBatchTest {

    @Mock InterestAccrualMapper interestAccrualMapper;
    @Mock InterestAccrualService interestAccrualService;
    @InjectMocks InterestAccrualBatch interestAccrualBatch;

    @Test
    void 한_계좌가_실패해도_나머지_계좌는_적립한다() {
        LocalDate 적립일 = LocalDate.of(2026, 1, 10);
        AccrualTarget 실패 = new AccrualTarget(1L, 1_000_000L);
        AccrualTarget 정상 = new AccrualTarget(2L, 1_000_000L);
        given(interestAccrualMapper.findTargets(eq(적립일), any())).willReturn(List.of(실패, 정상));
        willThrow(new IllegalStateException("실패"))
                .given(interestAccrualService)
                .accrueAccount(실패, 적립일);

        interestAccrualBatch.accrue(적립일);

        verify(interestAccrualService, times(1)).accrueAccount(정상, 적립일);
    }
}
