package com.ht.mini_bank.accounts.mapper;

import com.ht.mini_bank.accounts.domain.AccountTx;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AccountTxMapper {
    void insert(AccountTx accountTx);
    long nextTransferNo();
    List<AccountTx> findByAccountId(@Param("accountId") long accountId);
}
