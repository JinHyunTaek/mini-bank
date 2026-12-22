package com.ht.mini_bank.accounts;

import com.ht.mini_bank.TestcontainersConfiguration;
import com.ht.mini_bank.accounts.domain.AccountTx;
import com.ht.mini_bank.accounts.domain.TxType;
import com.ht.mini_bank.accounts.dto.DepositRequest;
import com.ht.mini_bank.accounts.dto.OpenAccountRequest;
import com.ht.mini_bank.accounts.dto.TransferRequest;
import com.ht.mini_bank.accounts.mapper.AccountMapper;
import com.ht.mini_bank.accounts.mapper.AccountTxMapper;
import com.ht.mini_bank.accounts.service.AccountService;
import com.ht.mini_bank.global.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class TransferConcurrencyTest {

    @Autowired
    AccountService accountService;
    @Autowired
    private AccountTxMapper accountTxMapper;
    @Autowired
    private AccountMapper accountMapper;

    @Test
    void 잔액_10000에서_1000원씩_20번_동시_출금하면_10번만_성공() throws Exception {
        String from = 개설_후_입금(10_000);
        String to = 개설_후_입금(0);

        int threads = 20;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(1);   // 동시에 출발시키기 위한 신호
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger insufficient = new AtomicInteger();
        AtomicInteger others = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    ready.await();
                    accountService.transfer(new TransferRequest(from, to, 1_000));
                    success.incrementAndGet();
                } catch (BusinessException e) {
                    insufficient.incrementAndGet();
                } catch (Exception ignored) {
                    others.incrementAndGet();
                } finally {
                    done.countDown();
                }
            });
        }
        ready.countDown();      // 일제히 출발
        // 메인 스레드가 20개 작업이 모두 끝날 때까지 대기 (await는 0이면, 반환(대기 종료).)
        assertThat(done.await(30, TimeUnit.SECONDS)).isTrue();
        pool.shutdown();

        assertThat(success.get()).isEqualTo(10);
        assertThat(insufficient.get()).isEqualTo(10);
        assertThat(others.get()).isEqualTo(0);
        assertThat(잔액(from)).isZero();
        assertThat(잔액(to)).isEqualTo(10_000);
        assertThat(accountTxMapper.findByAccountId(
                accountMapper.findByAccountNo(from).orElseThrow(IllegalStateException::new)
                        .getAccountId()
        ).stream().filter(tx -> tx.getTxType().equals(TxType.TRANSFER))).hasSize(10);
    }

    @Test
    void 양방향동시이체시_데드락없이_모두성공() throws Exception {
        String userA = 개설_후_입금(10_000);
        String userB = 개설_후_입금(10_000);

        int threads = 20;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger others = new AtomicInteger();
        AtomicInteger success = new AtomicInteger();
        AtomicInteger insufficient = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            boolean aToB = i % 2 == 0;
            pool.submit(() -> {
                try {
                    ready.await();
                    accountService.transfer(new TransferRequest(
                            aToB ? userA : userB, aToB ? userB : userA, 1_000));
                    success.incrementAndGet();
                } catch (BusinessException e) {
                    insufficient.incrementAndGet();
                } catch (Exception e) {
                    // 데드락 발생 여부 확인
                    others.incrementAndGet();
                } finally {
                    done.countDown();
                }
            });
        }
        ready.countDown();
        pool.shutdown();

        assertThat(done.await(30, TimeUnit.SECONDS)).isTrue();
        assertThat(success.get()).isEqualTo(20);
        assertThat(insufficient.get()).isZero();
        assertThat(others.get()).isZero();
        assertThat(잔액(userA)).isEqualTo(10_000);
        assertThat(잔액(userB)).isEqualTo(10_000);
    }

    @Test
    void 계좌3개_순환이체시_데드락없이_성공() throws Exception {
        String userA = 개설_후_입금(10_000);
        String userB = 개설_후_입금(10_000);
        String userC = 개설_후_입금(10_000);

        int threads = 30;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger others = new AtomicInteger();
        AtomicInteger success = new AtomicInteger();
        AtomicInteger insufficient = new AtomicInteger();

        String[][] routes = new String[][]{
                {userA, userB}, {userB, userC}, {userC, userA},
        };
        for (int i = 0; i < threads; i++) {
            String[] r = routes[i % 3];
            pool.submit(() -> {
                try {
                    ready.await();
                    accountService.transfer(new TransferRequest(r[0], r[1], 1_000));
                    success.incrementAndGet();
                } catch (BusinessException e) {
                    insufficient.incrementAndGet();
                } catch (Exception e) {
                    // 데드락 발생 여부 확인
                    others.incrementAndGet();
                } finally {
                    done.countDown();
                }
            });
        }
        ready.countDown();
        pool.shutdown();
        assertThat(done.await(30, TimeUnit.SECONDS)).isTrue();

        List<Long> accountIds = Arrays.stream(routes).map(
                r -> accountMapper.findByAccountNo(r[0]).orElseThrow().getAccountId()
        ).toList();
        List<AccountTx> txs = accountIds.stream().map(id -> accountTxMapper
                .findByAccountId(id)).flatMap(List::stream).toList();
        List<AccountTx> transfers = txs.stream()
                .filter(t -> t.getTxType().equals(TxType.TRANSFER)).toList();

        assertThat(success.get()).isEqualTo(threads);
        assertThat(insufficient.get()).isZero();
        assertThat(others.get()).isZero();
        assertThat(잔액(userA)).isEqualTo(10_000);
        assertThat(잔액(userB)).isEqualTo(10_000);
        assertThat(잔액(userC)).isEqualTo(10_000);
        assertThat(transfers).hasSize(threads * 2);
        assertThat(transfers.stream().mapToLong(AccountTx::getAmount).sum()).isZero();
    }

    @Test
    void 같은계좌_동시입금_N건시_잔액_Nx금액남음() throws Exception {
        int amount = 1_000;
        int threads = 20;
        String user = 개설_후_입금(0);

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger others = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    ready.await();
                    accountService.deposit(user, new DepositRequest(amount));
                    success.incrementAndGet();
                } catch (Exception e) {
                    others.incrementAndGet();
                } finally {
                    done.countDown();
                }
            });
        }
        ready.countDown();
        pool.shutdown();
        assertThat(done.await(30, TimeUnit.SECONDS)).isTrue();

        long accountId = accountMapper.findByAccountNo(user).orElseThrow().getAccountId();
        List<AccountTx> txs = accountTxMapper.findByAccountId(accountId);

        assertThat(success.get()).isEqualTo(threads);
        assertThat(others.get()).isZero();
        assertThat(잔액(user)).isEqualTo(amount * threads);
        assertThat(txs).hasSize(threads);
        assertThat(txs).allMatch(t -> t.getTxType().equals(TxType.DEPOSIT));
        assertThat(txs.stream().mapToLong(AccountTx::getAmount).sum()).isEqualTo(잔액(user));
    }

    private String 개설_후_입금(int amount) {
        String accountNo = accountService.open(
                new OpenAccountRequest(UUID.randomUUID().toString().substring(20)));
        if (amount > 0)
            accountService.deposit(accountNo, new DepositRequest(amount));
        return accountNo;
    }

    private long 잔액(String accountNo) {
        return accountService.detail(accountNo).balance();
    }

}