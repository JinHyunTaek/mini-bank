package com.ht.mini_bank.interest;

import static org.assertj.core.api.Assertions.assertThat;

import com.ht.mini_bank.TestcontainersConfiguration;
import com.ht.mini_bank.accounts.domain.Account;
import com.ht.mini_bank.accounts.domain.AccountTx;
import com.ht.mini_bank.accounts.domain.ProductType;
import com.ht.mini_bank.accounts.domain.TxType;
import com.ht.mini_bank.accounts.mapper.AccountMapper;
import com.ht.mini_bank.accounts.mapper.AccountTxMapper;
import com.ht.mini_bank.accounts.service.AccountNoGenerator;
import com.ht.mini_bank.interest.batch.InterestPaymentBatch;
import com.ht.mini_bank.interest.domain.InterestAccrual;
import com.ht.mini_bank.interest.domain.InterestPayment;
import com.ht.mini_bank.interest.mapper.InterestAccrualMapper;
import com.ht.mini_bank.interest.mapper.InterestPaymentMapper;
import com.ht.mini_bank.interest.service.InterestPaymentService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** 월 지급을 실제 DB로 검사한다. 적립분은 365로 나누기 전 값으로 넣는다. 예: 30000 = 잔액 1,000,000원의 하루치 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class InterestPaymentIntegrationTest {

    static final YearMonth 일월 = YearMonth.of(2026, 1);
    static final YearMonth 이월 = YearMonth.of(2026, 2);
    static final LocalDate 일월_말일 = LocalDate.of(2026, 1, 31);
    static final LocalDate 이월_말일 = LocalDate.of(2026, 2, 28);

    @Autowired InterestPaymentBatch interestPaymentBatch;
    @Autowired InterestPaymentService interestPaymentService;
    @Autowired InterestAccrualMapper interestAccrualMapper;
    @Autowired InterestPaymentMapper interestPaymentMapper;
    @Autowired AccountMapper accountMapper;
    @Autowired AccountTxMapper accountTxMapper;
    @Autowired AccountNoGenerator accountNoGenerator;
    @Autowired JdbcTemplate jdbc;

    String accountNo;
    long accountId;

    @BeforeEach
    void setUp() {
        accountNo = accountNoGenerator.generateAccountNo();
        Account account = Account.open(accountNo, "이자", ProductType.PARKING);
        accountMapper.insert(account);
        accountId = account.getAccountId();
    }

    @Test
    void 한_달_적립분을_합산해_세후_금액을_지급한다() {
        일월_31일분_적립();

        interestPaymentBatch.pay(일월);

        assertThat(잔액()).isEqualTo(114_964);
        assertThat(이자_거래()).extracting(AccountTx::getAmount).containsExactly(114_964L);
        List<InterestPayment> payments = 지급_기록();
        assertThat(payments).hasSize(1);
        지급_금액(payments.get(0), 일월_말일, 135_890, 19_024, 1_902, 114_964);
        assertThat(적립분()).hasSize(31);
        assertThat(적립분())
                .extracting(InterestAccrual::getPaymentId)
                .containsOnly(payments.get(0).getPaymentId());
    }

    @Test
    void 날마다_버리지_않고_합산한_뒤_버린다() {
        적립(LocalDate.of(2026, 1, 1), "30000");
        적립(LocalDate.of(2026, 1, 2), "1065000");

        interestPaymentBatch.pay(일월);

        assertThat(지급_기록()).hasSize(1);
        지급_금액(지급_기록().get(0), 일월_말일, 3_000, 420, 42, 2_538);
        assertThat(잔액()).isEqualTo(2_538);
    }

    @Test
    void 같은_달로_두_번_실행해도_한_번만_지급된다() {
        일월_31일분_적립();

        interestPaymentBatch.pay(일월);
        interestPaymentBatch.pay(일월);

        assertThat(지급_기록()).hasSize(1);
        assertThat(이자_거래()).hasSize(1);
        assertThat(잔액()).isEqualTo(114_964);
    }

    @Test
    void 동시에_실행해도_한_번만_지급된다() throws Exception {
        일월_31일분_적립();
        int threads = 2;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger errors = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    ready.await();
                    interestPaymentService.payAccount(accountNo, 일월_말일);
                } catch (Exception e) {
                    errors.incrementAndGet();
                } finally {
                    done.countDown();
                }
            });
        }
        ready.countDown();
        pool.shutdown();

        assertThat(done.await(30, TimeUnit.SECONDS)).isTrue();
        assertThat(errors.get()).isZero();
        assertThat(지급_기록()).hasSize(1);
        assertThat(이자_거래()).hasSize(1);
        assertThat(잔액()).isEqualTo(114_964);
    }

    @Test
    void 지지난달_미지급분도_함께_지급한다() {
        적립(LocalDate.of(2026, 1, 15), "30000");
        적립(LocalDate.of(2026, 2, 15), "30000");

        interestPaymentBatch.pay(이월);

        assertThat(지급_기록()).hasSize(1);
        지급_금액(지급_기록().get(0), 이월_말일, 164, 22, 2, 140);
        assertThat(잔액()).isEqualTo(140);
    }

    @Test
    void 지급이_끝난_뒤_생긴_지난달_적립분은_다음_달에_지급한다() {
        적립(LocalDate.of(2026, 1, 30), "30000");
        interestPaymentBatch.pay(일월);
        적립(일월_말일, "30000");

        interestPaymentBatch.pay(일월);
        assertThat(지급_기록()).hasSize(1);
        assertThat(잔액()).isEqualTo(70);

        interestPaymentBatch.pay(이월);
        assertThat(지급_기록()).hasSize(2);
        지급_금액(지급_기록().get(1), 이월_말일, 82, 11, 1, 70);
        assertThat(잔액()).isEqualTo(140);
    }

    @Test
    void 이미_지급한_달을_서비스로_직접_다시_지급해도_지급되지_않는다() {
        적립(LocalDate.of(2026, 1, 30), "30000");
        interestPaymentBatch.pay(일월);
        적립(일월_말일, "30000");

        interestPaymentService.payAccount(accountNo, 일월_말일);

        assertThat(지급_기록()).hasSize(1);
        assertThat(잔액()).isEqualTo(70);
        assertThat(적립분()).hasSize(2);
        assertThat(적립분().get(1).getAccrualDate()).isEqualTo(일월_말일);
        assertThat(적립분().get(1).getPaymentId()).isNull();
    }

    @Test
    void 당월_적립분은_지급하지_않는다() {
        적립(LocalDate.of(2026, 1, 1), "30000");
        적립(LocalDate.of(2026, 2, 1), "30000");

        interestPaymentBatch.pay(일월);

        assertThat(지급_기록()).hasSize(1);
        지급_금액(지급_기록().get(0), 일월_말일, 82, 11, 1, 70);
        assertThat(적립분()).hasSize(2);
        assertThat(적립분().get(0).getPaymentId()).isNotNull();
        assertThat(적립분().get(1).getPaymentId()).isNull();
    }

    @Test
    void 합계가_1원_미만이면_0원으로_기록하고_다음_달로_이월하지_않는다() {
        적립(LocalDate.of(2026, 1, 15), "300");
        적립(LocalDate.of(2026, 2, 15), "300");

        interestPaymentBatch.pay(일월);
        interestPaymentBatch.pay(이월);

        assertThat(지급_기록()).hasSize(2);
        지급_금액(지급_기록().get(0), 일월_말일, 0, 0, 0, 0);
        지급_금액(지급_기록().get(1), 이월_말일, 0, 0, 0, 0);
        assertThat(이자_거래()).isEmpty();
        assertThat(잔액()).isZero();
    }

    @Test
    void 비활성_계좌는_건너뛰고_미지급으로_남긴다() {
        적립(LocalDate.of(2026, 1, 15), "30000");
        jdbc.update("UPDATE account SET status = 'SUSPENDED' WHERE account_id = ?", accountId);

        interestPaymentBatch.pay(일월);
        interestPaymentService.payAccount(accountNo, 일월_말일);

        assertThat(지급_기록()).isEmpty();
        assertThat(이자_거래()).isEmpty();
        assertThat(적립분()).hasSize(1);
        assertThat(적립분().get(0).getPaymentId()).isNull();
    }

    private void 일월_31일분_적립() {
        for (int day = 1; day <= 31; day++) {
            적립(LocalDate.of(2026, 1, day), "1600000");
        }
    }

    private void 적립(LocalDate date, String annualInterest) {
        interestAccrualMapper.insert(
                InterestAccrual.of(accountId, date, 0L, new BigDecimal(annualInterest)));
    }

    private void 지급_금액(
            InterestPayment payment,
            LocalDate accruedThrough,
            long gross,
            long incomeTax,
            long localIncomeTax,
            long net) {
        assertThat(payment.getAccruedThrough()).isEqualTo(accruedThrough);
        assertThat(payment.getGrossAmount()).isEqualTo(gross);
        assertThat(payment.getIncomeTax()).isEqualTo(incomeTax);
        assertThat(payment.getLocalIncomeTax()).isEqualTo(localIncomeTax);
        assertThat(payment.getNetAmount()).isEqualTo(net);
    }

    private long 잔액() {
        return accountMapper.findByAccountNo(accountNo).orElseThrow().getBalance();
    }

    private List<AccountTx> 이자_거래() {
        return accountTxMapper.findByAccountId(accountId).stream()
                .filter(tx -> tx.getTxType() == TxType.INTEREST)
                .toList();
    }

    private List<InterestPayment> 지급_기록() {
        return interestPaymentMapper.findByAccountId(accountId);
    }

    private List<InterestAccrual> 적립분() {
        return interestAccrualMapper.findByAccountId(accountId);
    }
}
