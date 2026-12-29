package com.ht.mini_bank.interest;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.ht.mini_bank.accounts.domain.Account;
import com.ht.mini_bank.accounts.domain.ProductType;
import com.ht.mini_bank.accounts.mapper.AccountMapper;
import com.ht.mini_bank.accounts.mapper.AccountTxMapper;
import com.ht.mini_bank.interest.domain.InterestPayment;
import com.ht.mini_bank.interest.domain.UnpaidInterest;
import com.ht.mini_bank.interest.mapper.InterestAccrualMapper;
import com.ht.mini_bank.interest.mapper.InterestPaymentMapper;
import com.ht.mini_bank.interest.service.InterestPaymentService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/** 지급 도중 적립분이 끼어든 상황을 가짜 매퍼로 만들어 검사한다. */
@ExtendWith(MockitoExtension.class)
class InterestPaymentServiceTest {

    @Mock AccountMapper accountMapper;
    @Mock AccountTxMapper accountTxMapper;
    @Mock InterestAccrualMapper interestAccrualMapper;
    @Mock InterestPaymentMapper interestPaymentMapper;
    @InjectMocks InterestPaymentService interestPaymentService;

    @Test
    void 합산_건수와_지급_처리_건수가_다르면_예외를_던지고_입금하지_않는다() {
        LocalDate 말일 = LocalDate.of(2026, 1, 31);
        Account account = Account.open("1000000", "이자", ProductType.PARKING);
        ReflectionTestUtils.setField(account, "accountId", 1L);
        given(accountMapper.findByAccountNoForUpdate("1000000")).willReturn(Optional.of(account));
        given(interestAccrualMapper.sumUnpaid(1L, 말일))
                .willReturn(new UnpaidInterest(1, new BigDecimal("30000")));
        // 실제 매퍼처럼 insert할 때 ID를 채운다
        willAnswer(
                        call -> {
                            InterestPayment payment = call.getArgument(0);
                            ReflectionTestUtils.setField(payment, "paymentId", 10L);
                            return null;
                        })
                .given(interestPaymentMapper)
                .insert(any());
        given(interestAccrualMapper.markPaid(1L, 말일, 10L)).willReturn(2);

        assertThatThrownBy(() -> interestPaymentService.payAccount("1000000", 말일))
                .isInstanceOf(IllegalStateException.class);

        verify(accountMapper, never()).plusBalance(anyString(), anyLong());
        verify(accountTxMapper, never()).insert(any());
    }
}
