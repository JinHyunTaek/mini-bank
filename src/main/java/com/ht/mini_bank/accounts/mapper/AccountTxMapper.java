package com.ht.mini_bank.accounts.mapper;

import com.ht.mini_bank.accounts.domain.AccountTx;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AccountTxMapper {
    void insert(AccountTx accountTx);
    long nextTransferNo();
}
