package com.ht.mini_bank.interest;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ht.mini_bank.TestcontainersConfiguration;
import com.ht.mini_bank.accounts.domain.Account;
import com.ht.mini_bank.accounts.domain.ProductType;
import com.ht.mini_bank.accounts.mapper.AccountMapper;
import com.ht.mini_bank.interest.domain.InterestAccrual;
import com.ht.mini_bank.interest.domain.InterestPayment;
import com.ht.mini_bank.interest.domain.InterestPayout;
import com.ht.mini_bank.interest.mapper.InterestAccrualMapper;
import com.ht.mini_bank.interest.mapper.InterestPaymentMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 적립·지급 테이블의 유니크 키와 CHECK 제약을 검사한다. */
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class InterestMapperTest {

    static final LocalDate 말일 = LocalDate.of(2026, 1, 31);

    @Autowired AccountMapper accountMapper;
    @Autowired InterestAccrualMapper interestAccrualMapper;
    @Autowired InterestPaymentMapper interestPaymentMapper;

    long accountId;

    @BeforeEach
    void setUp() {
        Account account = Account.open("10044444444444444444", "이자", ProductType.PARKING);
        accountMapper.insert(account);
        accountId = account.getAccountId();
    }

    @Test
    void 같은_계좌와_날짜로_적립을_두_번_넣으면_실패() {
        interestAccrualMapper.insert(InterestAccrual.of(accountId, 말일, 0L, BigDecimal.ONE));

        assertThatThrownBy(() ->
                        interestAccrualMapper.insert(
                                InterestAccrual.of(accountId, 말일, 0L, BigDecimal.TEN)))
                .isInstanceOf(DuplicateKeyException.class)
                .hasMessageContaining("UQ_INTEREST_ACCRUAL");
    }

    @Test
    void 같은_계좌와_기간으로_지급을_두_번_넣으면_실패() {
        InterestPayout payout = new InterestPayout(100, 14, 1, 85);
        interestPaymentMapper.insert(InterestPayment.of(accountId, 말일, payout));

        assertThatThrownBy(() ->
                        interestPaymentMapper.insert(InterestPayment.of(accountId, 말일, payout)))
                .isInstanceOf(DuplicateKeyException.class)
                .hasMessageContaining("UQ_INTEREST_PAYMENT");
    }

    @Test
    void 세후가_세전에서_세금을_뺀_값과_다르면_실패() {
        assertThatThrownBy(() ->
                        interestPaymentMapper.insert(
                                InterestPayment.of(
                                        accountId, 말일, new InterestPayout(100, 14, 1, 86))))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("CK_INTEREST_PAYMENT_NET");
    }
}
