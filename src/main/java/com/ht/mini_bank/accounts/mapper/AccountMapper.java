package com.ht.mini_bank.accounts.mapper;

import com.ht.mini_bank.accounts.domain.Account;
import org.apache.ibatis.annotations.Mapper;

import java.util.Optional;

@Mapper
public interface AccountMapper {
    Optional<Account> findByAccountNo(String accountNo);
    void insert(Account account);
}
