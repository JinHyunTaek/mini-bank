package com.ht.mini_bank.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.ht.mini_bank.TestcontainersConfiguration;
import com.ht.mini_bank.accounts.domain.Account;
import com.ht.mini_bank.accounts.domain.AccountTx;
import com.ht.mini_bank.accounts.domain.TxType;
import com.ht.mini_bank.accounts.mapper.AccountMapper;
import com.ht.mini_bank.accounts.mapper.AccountTxMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
public class AccountTxMapperTest {

    static final long MISSING_ACCOUNT_ID = 987_654_321L;

    @Autowired AccountMapper accountMapper;
    @Autowired AccountTxMapper accountTxMapper;
    @Autowired JdbcTemplate jdbc;

    Account a;
    Account b;

    @BeforeEach
    void setUp() {
        a = Account.open("10011111111111111111", "에이");
        b = Account.open("10022222222222222222", "비이");
        accountMapper.insert(a);
        accountMapper.insert(b);
    }

    // ----- FK -----

    @Test
    void 없는_account_id로_입금_tx를_넣으면_FK_위반() {
        Account ghost = Account.open("10033333333333333333", "유령");
        ReflectionTestUtils.setField(ghost, "accountId", MISSING_ACCOUNT_ID);

        assertThatThrownBy(() -> accountTxMapper.insert(AccountTx.deposit(ghost, 1000L)))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("FK_ACCOUNT_ID");
    }

    @Test
    void 없는_counterpart_account_id로_이체_tx를_넣으면_FK_위반() {
        assertThatThrownBy(() ->
                        accountTxMapper.insert(
                                AccountTx.transfer(a, -1000L, MISSING_ACCOUNT_ID, 1L)))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("FK_COUNTERPART_ACCOUNT_ID");
    }

    // ----- NOT NULL -----

    @Test
    void account_id가_null이면_실패() {
        assertThatThrownBy(() -> insertTx(null, "DEPOSIT", 1000L, null, null))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ACCOUNT_ID");
    }

    @Test
    void tx_type이_null이면_실패() {
        assertThatThrownBy(() -> insertTx(a.getAccountId(), null, 1000L, null, null))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("TX_TYPE");
    }

    @Test
    void amount가_null이면_실패() {
        assertThatThrownBy(() -> insertTx(a.getAccountId(), "DEPOSIT", null, null, null))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("AMOUNT");
    }

    // ----- CHECK -----

    @Test
    void 허용되지_않은_tx_type이면_실패() {
        // 알 수 없는 타입은 ck_tx_type과 ck_tx_amount_sign에 동시에 걸려서 Oracle이 보고하는
        // 제약 이름이 고정되지 않는다. 그래서 위반 여부만 확인한다.
        assertThatThrownBy(() -> insertTx(a.getAccountId(), "REFUND", 1000L, null, null))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 입금에_counterpart가_있으면_실패() {
        assertThatThrownBy(
                        () -> insertTx(a.getAccountId(), "DEPOSIT", 1000L, b.getAccountId(), null))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("CK_TRANSFER_COUNTERPART");
    }

    @Test
    void 이체에_counterpart가_없으면_실패() {
        assertThatThrownBy(() -> insertTx(a.getAccountId(), "TRANSFER", -1000L, null, 1L))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("CK_TRANSFER_COUNTERPART");
    }

    @Test
    void 이체에_transfer_no가_없으면_실패() {
        assertThatThrownBy(() ->
                        insertTx(a.getAccountId(), "TRANSFER", -1000L, b.getAccountId(), null))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("CK_TRANSFER_NO_SEQ");
    }

    @Test
    void 입금에_transfer_no가_있으면_실패() {
        assertThatThrownBy(() -> insertTx(a.getAccountId(), "DEPOSIT", 1000L, null, 1L))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("CK_TRANSFER_NO_SEQ");
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void 입금_금액이_양수가_아니면_실패(long amount) {
        assertThatThrownBy(() -> insertTx(a.getAccountId(), "DEPOSIT", amount, null, null))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("CK_TX_AMOUNT_SIGN");
    }

    @ParameterizedTest
    @ValueSource(longs = {0, 1})
    void 출금_금액이_음수가_아니면_실패(long amount) {
        assertThatThrownBy(() -> insertTx(a.getAccountId(), "WITHDRAW", amount, null, null))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("CK_TX_AMOUNT_SIGN");
    }

    @Test
    void 이체_금액이_0이면_실패() {
        assertThatThrownBy(() -> insertTx(a.getAccountId(), "TRANSFER", 0L, b.getAccountId(), 1L))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("CK_TX_AMOUNT_SIGN");
    }

    @ParameterizedTest
    @ValueSource(longs = {-1000, 1000})
    void 이체_금액은_부호와_상관없이_0이_아니면_성공(long amount) {
        accountTxMapper.insert(AccountTx.transfer(a, amount, b.getAccountId(), 1L));

        assertThat(accountTxMapper.findByAccountId(a.getAccountId())).hasSize(1);
    }

    @Test
    void 자기_자신과의_이체면_실패() {
        assertThatThrownBy(() ->
                        accountTxMapper.insert(AccountTx.transfer(a, -1000L, a.getAccountId(), 1L)))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("CK_TX_COUNTERPART_ID");
    }

    // ----- PK -----

    @Test
    void 같은_transaction_id로_insert하면_실패() {
        jdbc.update(
                "INSERT INTO account_tx (transaction_id, account_id, tx_type, amount) "
                        + "VALUES (999, ?, 'DEPOSIT', 1000)",
                a.getAccountId());

        assertThatThrownBy(() ->
                        jdbc.update(
                                "INSERT INTO account_tx (transaction_id, account_id, tx_type,"
                                        + " amount) VALUES (999, ?, 'DEPOSIT', 1000)",
                                a.getAccountId()))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("PK_ACCOUNT_TX");
    }

    // ----- 정상 경로 -----

    @Test
    void 입금과_이체_tx를_insert하면_id가_채워지고_조회된다() {
        AccountTx deposit = AccountTx.deposit(a, 1000L);
        long transferNo = accountTxMapper.nextTransferNo();
        AccountTx out = AccountTx.transfer(a, -300L, b.getAccountId(), transferNo);
        AccountTx in = AccountTx.transfer(b, 300L, a.getAccountId(), transferNo);

        accountTxMapper.insert(deposit);
        accountTxMapper.insert(out);
        accountTxMapper.insert(in);

        assertThat(deposit.getTransactionId()).isNotNull();
        List<AccountTx> aTxs = accountTxMapper.findByAccountId(a.getAccountId());
        assertThat(aTxs)
                .extracting(AccountTx::getTxType)
                .containsExactly(TxType.DEPOSIT, TxType.TRANSFER);
        assertThat(aTxs.get(1).getTransferNo()).isEqualTo(transferNo);
        assertThat(aTxs.get(1).getCounterpartAccountId()).isEqualTo(b.getAccountId());
        assertThat(aTxs.get(0).getCreatedAt()).isNotNull();
        assertThat(accountTxMapper.findByAccountId(b.getAccountId())).hasSize(1);
    }

    private void insertTx(
            Long accountId, String txType, Long amount, Long counterpartId, Long transferNo) {
        jdbc.update(
                "INSERT INTO account_tx (transaction_id, account_id, tx_type, amount,"
                    + " counterpart_account_id, transfer_no) VALUES (account_tx_seq.NEXTVAL, ?, ?,"
                    + " ?, ?, ?)",
                accountId,
                txType,
                amount,
                counterpartId,
                transferNo);
    }

    // ----- V3 이자 거래 -----

    @Test
    void 이자_거래를_저장하고_조회한다() {
        accountTxMapper.insert(AccountTx.interest(a, 1L));

        List<AccountTx> txs = accountTxMapper.findByAccountId(a.getAccountId());
        assertThat(txs).hasSize(1);
        assertThat(txs.get(0).getTxType()).isEqualTo(TxType.INTEREST);
        assertThat(txs.get(0).getAmount()).isEqualTo(1L);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void 이자_금액이_양수가_아니면_실패(long amount) {
        assertThatThrownBy(() -> insertTx(a.getAccountId(), "INTEREST", amount, null, null))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("CK_TX_AMOUNT_SIGN");
    }

    @Test
    void created_at은_UTC로_저장된다() {
        accountTxMapper.insert(AccountTx.deposit(a, 1000L));

        assertThat(accountTxMapper.findByAccountId(a.getAccountId()).get(0).getCreatedAt())
                .isCloseTo(LocalDateTime.now(ZoneOffset.UTC), within(5, ChronoUnit.MINUTES));
    }
}
