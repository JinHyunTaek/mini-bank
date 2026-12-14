package com.ht.mini_bank.accounts;

import com.ht.mini_bank.TestcontainersConfiguration;
import com.ht.mini_bank.accounts.domain.Account;
import com.ht.mini_bank.accounts.domain.AccountStatus;
import com.ht.mini_bank.accounts.mapper.AccountMapper;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
public class AccountMapperTest {

    final String owner = "홍길동";
    final String accountNo = "1001234567";

    @Autowired
    AccountMapper accountMapper;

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
        assertThatThrownBy(() -> accountMapper.insert(account2)).isInstanceOf(DuplicateKeyException.class);
    }

}
