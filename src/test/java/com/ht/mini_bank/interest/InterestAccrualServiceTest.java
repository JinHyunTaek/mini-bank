package com.ht.mini_bank.interest;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;

import com.ht.mini_bank.interest.domain.AccrualTarget;
import com.ht.mini_bank.interest.mapper.InterestAccrualMapper;
import com.ht.mini_bank.interest.service.InterestAccrualService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.time.LocalDate;

/** 배치 두 개가 겹쳐 적립이 중복된 상황을 가짜 매퍼로 만들어 검사한다. */
@ExtendWith(MockitoExtension.class)
class InterestAccrualServiceTest {

    @Mock InterestAccrualMapper interestAccrualMapper;
    @InjectMocks InterestAccrualService interestAccrualService;

    @Test
    void 다른_배치가_먼저_적립했으면_오류_없이_넘어간다() {
        willThrow(DuplicateKeyException.class).given(interestAccrualMapper).insert(any());

        assertThatCode(() ->
                        interestAccrualService.accrueAccount(
                                new AccrualTarget(1L, 1_000_000L), LocalDate.of(2026, 1, 10)))
                .doesNotThrowAnyException();
        verify(interestAccrualMapper).insert(any());
    }
}
