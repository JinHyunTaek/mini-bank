package com.ht.mini_bank.interest;

import static org.assertj.core.api.Assertions.assertThat;

import com.ht.mini_bank.TestcontainersConfiguration;
import com.ht.mini_bank.accounts.service.AccountNoGenerator;
import com.ht.mini_bank.interest.batch.InterestAccrualBatch;
import com.ht.mini_bank.interest.domain.InterestAccrual;
import com.ht.mini_bank.interest.mapper.InterestAccrualMapper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** 일별 적립을 실제 DB로 검사한다. created_at은 UTC로 넣는다. 한국 시간 1월 11일 00:00 = UTC 1월 10일 15:00 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class InterestAccrualIntegrationTest {

    static final LocalDate 적립일 = LocalDate.of(2026, 1, 10);
    static final String 전에_개설 = "2026-01-01T00:00:00";

    @Autowired InterestAccrualBatch interestAccrualBatch;
    @Autowired InterestAccrualMapper interestAccrualMapper;
    @Autowired AccountNoGenerator accountNoGenerator;
    @Autowired JdbcTemplate jdbc;

    @Test
    void 하루에_여러_번_입출금해도_마감_잔액으로_적립한다() {
        long id = 계좌("PARKING", "ACTIVE", 전에_개설);
        거래(id, "DEPOSIT", 1_000_000, "2026-01-10T01:00:00");
        거래(id, "WITHDRAW", -300_000, "2026-01-10T05:00:00");

        interestAccrualBatch.accrue(적립일);

        적립_한_건(id, 700_000, "21000");
    }

    @Test
    void 한국_시간_자정_직전_거래는_포함하고_자정_거래는_뺀다() {
        long id = 계좌("PARKING", "ACTIVE", 전에_개설);
        거래(id, "DEPOSIT", 1_000_000, "2026-01-10T14:59:59");
        거래(id, "DEPOSIT", 500_000, "2026-01-10T15:00:00");

        interestAccrualBatch.accrue(적립일);

        적립_한_건(id, 1_000_000, "30000");
    }

    @Test
    void 잔액이_0원이면_0원으로_적립한다() {
        long id = 계좌("PARKING", "ACTIVE", 전에_개설);

        interestAccrualBatch.accrue(적립일);

        적립_한_건(id, 0, "0");
    }

    @Test
    void 같은_날짜로_두_번_실행해도_한_번만_적립된다() {
        long id = 백만원_계좌("PARKING", "ACTIVE");

        interestAccrualBatch.accrue(적립일);
        interestAccrualBatch.accrue(적립일);

        적립_한_건(id, 1_000_000, "30000");
    }

    @Test
    void 동시에_실행해도_한_번만_적립되고_오류가_없다() throws Exception {
        long id = 백만원_계좌("PARKING", "ACTIVE");
        int threads = 2;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger errors = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    ready.await();
                    interestAccrualBatch.accrue(적립일);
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
        적립_한_건(id, 1_000_000, "30000");
    }

    @Test
    void NORMAL_계좌는_적립되지_않는다() {
        long id = 백만원_계좌("NORMAL", "ACTIVE");

        interestAccrualBatch.accrue(적립일);

        assertThat(interestAccrualMapper.findByAccountId(id)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"SUSPENDED", "CLOSED"})
    void ACTIVE가_아닌_계좌는_적립되지_않는다(String status) {
        long id = 백만원_계좌("PARKING", status);

        interestAccrualBatch.accrue(적립일);

        assertThat(interestAccrualMapper.findByAccountId(id)).isEmpty();
    }

    @Test
    void 자정이_지나_개설된_계좌에는_전날분이_적립되지_않는다() {
        long id = 계좌("PARKING", "ACTIVE", "2026-01-10T15:05:00"); // 한국 시간 1월 11일 00:05

        interestAccrualBatch.accrue(적립일);

        assertThat(interestAccrualMapper.findByAccountId(id)).isEmpty();
    }

    private void 적립_한_건(long accountId, long closingBalance, String annualInterest) {
        List<InterestAccrual> accruals = interestAccrualMapper.findByAccountId(accountId);
        assertThat(accruals).hasSize(1);
        assertThat(accruals.get(0).getAccrualDate()).isEqualTo(적립일);
        assertThat(accruals.get(0).getClosingBalance()).isEqualTo(closingBalance);
        assertThat(accruals.get(0).getAnnualInterest()).isEqualByComparingTo(annualInterest);
        assertThat(accruals.get(0).getPaymentId()).isNull();
    }

    private long 백만원_계좌(String productType, String status) {
        long id = 계좌(productType, status, 전에_개설);
        거래(id, "DEPOSIT", 1_000_000, "2026-01-05T00:00:00");
        return id;
    }

    private long 계좌(String productType, String status, String createdAtUtc) {
        long id = jdbc.queryForObject("SELECT account_seq.NEXTVAL FROM DUAL", Long.class);
        jdbc.update(
                "INSERT INTO account (account_id, account_no, owner, status, product_type,"
                        + " created_at) VALUES (?, ?, '이자', ?, ?, ?)",
                id,
                accountNoGenerator.generateAccountNo(),
                status,
                productType,
                LocalDateTime.parse(createdAtUtc));
        return id;
    }

    private void 거래(long accountId, String txType, long amount, String createdAtUtc) {
        jdbc.update(
                "INSERT INTO account_tx (transaction_id, account_id, tx_type, amount, created_at)"
                        + " VALUES (account_tx_seq.NEXTVAL, ?, ?, ?, ?)",
                accountId,
                txType,
                amount,
                LocalDateTime.parse(createdAtUtc));
    }
}
