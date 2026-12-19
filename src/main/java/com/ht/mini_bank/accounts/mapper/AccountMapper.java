package com.ht.mini_bank.accounts.mapper;

import com.ht.mini_bank.accounts.domain.Account;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

@Mapper
public interface AccountMapper {
    Optional<Account> findByAccountNo(String accountNo);
    Optional<Account> findByAccountNoForUpdate(String accountNo);
    void insert(Account account);
    void plusBalance(@Param("accountNo") String accountNo, @Param("amount") long amount);
}
