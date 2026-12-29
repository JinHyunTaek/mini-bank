package com.ht.mini_bank.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ht.mini_bank.TestcontainersConfiguration;
import com.ht.mini_bank.accounts.domain.Account;
import com.ht.mini_bank.accounts.domain.AccountStatus;
import com.ht.mini_bank.accounts.domain.ProductType;
import com.ht.mini_bank.accounts.mapper.AccountMapper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.UncategorizedSQLException;
import org.springframework.jdbc.core.JdbcTemplate;

@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
public class AccountMapperTest {

    final String owner = "홍길동";
    final String accountNo = "10012345678901234567";

    @Autowired AccountMapper accountMapper;
    @Autowired JdbcTemplate jdbc;

    @Test
    void insert하면_ID가_채워지고_계좌번호로_조회된다() {
        // given
        Account account = Account.open(accountNo, owner);

        // when
        accountMapper.insert(account);
        Account found = accountMapper.findByAccountNo(accountNo).get();

        // then
        assertThat(account.getAccountId()).isNotNull();
        assertThat(found.getCreatedAt()).isNotNull();
        assertThat(found.getOwner()).isEqualTo(owner);
        assertThat(found.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(found.getBalance()).isZero();
    }

    @Test
    void 같은계좌번호를_중복으로_insert하면_DuplicateKeyException_예외가_발생한다() {
        // given
        Account account1 = Account.open(accountNo, owner);
        Account account2 = Account.open(accountNo, "owner123");

        // when & then
        accountMapper.insert(account1);
        assertThatThrownBy(() -> accountMapper.insert(account2))
                .isInstanceOf(DuplicateKeyException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "1", "12", "1231231231231231231", "123123123123123123123"})
    void 계좌번호길이가_ACCOUNT_NO_LENGTH아니면_SQLIntegrityConstraintViolationException예외발생(
            String wrongAccountNo) {
        // given
        Account account = Account.open(wrongAccountNo, owner);
        // when & when
        assertThatThrownBy(() -> accountMapper.insert(account))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 없는_계좌번호면_empty() {
        assertThat(accountMapper.findByAccountNo("10099999999999999999")).isEmpty();
    }

    // ===== V1/V2 제약 검증 =====

    @Test
    void 계좌번호가_20자리여도_숫자가_아닌_문자가_있으면_실패() {
        Account account = Account.open("1001234567890123456a", owner);

        assertThatThrownBy(() -> accountMapper.insert(account))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("CK_ACCOUNT_NO_FORMAT");
    }

    @Test
    void 계좌번호가_null이면_실패() {
        Account account = Account.open(null, owner);

        assertThatThrownBy(() -> accountMapper.insert(account))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ACCOUNT_NO");
    }

    @Test
    void owner가_null이면_실패() {
        Account account = Account.open(accountNo, null);

        assertThatThrownBy(() -> accountMapper.insert(account))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("OWNER");
    }

    @Test
    void owner가_50자를_넘으면_실패() {
        Account account = Account.open(accountNo, "가".repeat(51));

        // ORA-12899는 Spring이 DataIntegrityViolationException으로 매핑하지 않는다
        assertThatThrownBy(() -> accountMapper.insert(account))
                .isInstanceOf(UncategorizedSQLException.class)
                .hasMessageContaining("ORA-12899");
    }

    @Test
    void owner가_50자면_성공() {
        Account account = Account.open(accountNo, "가".repeat(50));

        accountMapper.insert(account);

        assertThat(accountMapper.findByAccountNo(accountNo)).isPresent();
    }

    @Test
    void status가_null이면_실패() {
        assertThatThrownBy(() -> insertAccountJdbc(accountNo, null, 0L))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("STATUS");
    }

    @Test
    void 허용되지_않은_status면_실패() {
        assertThatThrownBy(() -> insertAccountJdbc(accountNo, "FROZEN", 0L))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("CK_STATUS");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ACTIVE", "SUSPENDED", "CLOSED"})
    void 허용된_status는_모두_insert_성공(String status) {
        insertAccountJdbc(accountNo, status, 0L);

        assertThat(accountMapper.findByAccountNo(accountNo).get().getStatus())
                .isEqualTo(AccountStatus.valueOf(status));
    }

    @Test
    void 초기_잔액이_음수면_실패() {
        assertThatThrownBy(() -> insertAccountJdbc(accountNo, "ACTIVE", -1L))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("CK_ACCOUNT_BALANCE");
    }

    @Test
    void 잔액보다_큰_금액을_차감하면_실패() {
        accountMapper.insert(Account.open(accountNo, owner));
        accountMapper.plusBalance(accountNo, 500L);

        assertThatThrownBy(() -> accountMapper.plusBalance(accountNo, -501L))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("CK_ACCOUNT_BALANCE");
    }

    @Test
    void 잔액과_같은_금액을_차감하면_잔액_0() {
        accountMapper.insert(Account.open(accountNo, owner));
        accountMapper.plusBalance(accountNo, 500L);

        accountMapper.plusBalance(accountNo, -500L);

        assertThat(accountMapper.findByAccountNo(accountNo).get().getBalance()).isZero();
    }

    @Test
    void 같은_account_id로_insert하면_실패() {
        jdbc.update(
                "INSERT INTO account (account_id, account_no, owner, status) VALUES (999, ?, ?,"
                        + " 'ACTIVE')",
                accountNo,
                owner);

        assertThatThrownBy(() ->
                        jdbc.update(
                                "INSERT INTO account (account_id, account_no, owner, status) VALUES"
                                        + " (999, ?, ?, 'ACTIVE')",
                                "10099999999999999999",
                                owner))
                .isInstanceOf(DuplicateKeyException.class)
                .hasMessageContaining("PK_ACCOUNT");
    }

    private void insertAccountJdbc(String no, String status, long balance) {
        jdbc.update(
                "INSERT INTO account (account_id, account_no, owner, status, balance) "
                        + "VALUES (account_seq.NEXTVAL, ?, ?, ?, ?)",
                no,
                owner,
                status,
                balance);
    }

    // ===== V3 상품 종류 =====

    @Test
    void 허용되지_않은_product_type이면_실패() {
        assertThatThrownBy(() ->
                        jdbc.update(
                                "INSERT INTO account (account_id, account_no, owner, status,"
                                        + " product_type) VALUES (account_seq.NEXTVAL, ?, ?,"
                                        + " 'ACTIVE', 'SAVINGS')",
                                accountNo,
                                owner))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("CK_ACCOUNT_PRODUCT_TYPE");
    }

    @Test
    void product_type을_생략하면_NORMAL이다() {
        insertAccountJdbc(accountNo, "ACTIVE", 0L);

        assertThat(accountMapper.findByAccountNo(accountNo).orElseThrow().getProductType())
                .isEqualTo(ProductType.NORMAL);
    }

    @Test
    void PARKING_계좌를_저장하고_조회한다() {
        accountMapper.insert(Account.open(accountNo, owner, ProductType.PARKING));

        assertThat(accountMapper.findByAccountNo(accountNo).orElseThrow().getProductType())
                .isEqualTo(ProductType.PARKING);
        assertThat(accountMapper.findByAccountNoForUpdate(accountNo).orElseThrow().getProductType())
                .isEqualTo(ProductType.PARKING);
    }
}
