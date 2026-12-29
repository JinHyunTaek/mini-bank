package com.ht.mini_bank.interest;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.ht.mini_bank.interest.batch.InterestPaymentBatch;
import com.ht.mini_bank.interest.mapper.InterestPaymentMapper;
import com.ht.mini_bank.interest.service.InterestPaymentService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/** 지급 배치가 한 계좌의 실패를 다른 계좌로 번지지 않게 하는지 검사한다. */
@ExtendWith(MockitoExtension.class)
class InterestPaymentBatchTest {

    @Mock InterestPaymentMapper interestPaymentMapper;
    @Mock InterestPaymentService interestPaymentService;
    @InjectMocks InterestPaymentBatch interestPaymentBatch;

    @Test
    void 한_계좌가_실패해도_나머지_계좌는_지급한다() {
        LocalDate 말일 = LocalDate.of(2026, 1, 31);
        given(interestPaymentMapper.findPayableAccountNos(말일)).willReturn(List.of("1", "2"));
        willThrow(new IllegalStateException("실패"))
                .given(interestPaymentService)
                .payAccount("1", 말일);

        interestPaymentBatch.pay(YearMonth.of(2026, 1));

        verify(interestPaymentService, times(1)).payAccount("2", 말일);
    }
}
