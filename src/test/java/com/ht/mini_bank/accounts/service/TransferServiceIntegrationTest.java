package com.ht.mini_bank.accounts.service;

import com.ht.mini_bank.TestcontainersConfiguration;
import com.ht.mini_bank.accounts.domain.Account;
import com.ht.mini_bank.accounts.domain.AccountTx;
import com.ht.mini_bank.accounts.domain.TxType;
import com.ht.mini_bank.accounts.dto.DepositRequest;
import com.ht.mini_bank.accounts.dto.OpenAccountRequest;
import com.ht.mini_bank.accounts.dto.TransferRequest;
import com.ht.mini_bank.accounts.mapper.AccountMapper;
import com.ht.mini_bank.accounts.mapper.AccountTxMapper;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
public class TransferServiceIntegrationTest {

    @Autowired
    AccountService accountService;
    @Autowired
    private AccountTxMapper accountTxMapper;
    @Autowired
    private AccountMapper accountMapper;

    @Test
    void 이체시_송수신계좌_올바르게저장(){
        // given
        int depositAmount = 1000;
        Account a = saveAndDeposit(depositAmount);
        Account b = saveAndDeposit(depositAmount);
        Account small = a.getAccountNo().compareTo(b.getAccountNo()) < 0 ? a : b;
        Account large = small.getAccountId().equals(a.getAccountId()) ? b : a;

        int smallTransferAmount = 1000;
        int largeTransferAmount = 500;

        // when
        accountService.transfer(new TransferRequest(
                small.getAccountNo(), large.getAccountNo(), smallTransferAmount));
        accountService.transfer(new TransferRequest(large.getAccountNo(), small.getAccountNo(), largeTransferAmount));

        Account findSmall = accountMapper.findByAccountNo(small.getAccountNo()).orElseThrow(IllegalStateException::new);
        Account findLarge = accountMapper.findByAccountNo(large.getAccountNo()).orElseThrow(IllegalStateException::new);
        List<AccountTx> smallTransfers = accountTxMapper.findByAccountId(findSmall.getAccountId()).stream()
                .filter(tx -> tx.getTxType() == TxType.TRANSFER).toList();
        List<AccountTx> largeTransfers = accountTxMapper.findByAccountId(findLarge.getAccountId()).stream()
                .filter(tx -> tx.getTxType() == TxType.TRANSFER).toList();

        // then
        assertThat(findSmall.getBalance()).isEqualTo(
                small.getBalance() + largeTransferAmount - smallTransferAmount);
        assertThat(findLarge.getBalance()).isEqualTo(
                large.getBalance() + smallTransferAmount - largeTransferAmount);
        assertThat(smallTransfers).hasSize(2);
        assertThat(largeTransfers).hasSize(2);
        smallTransfers.forEach((tx) ->
                assertThat(tx.getCounterpartAccountId()).isEqualTo(large.getAccountId()));
        largeTransfers.forEach((tx) ->
                assertThat(tx.getCounterpartAccountId()).isEqualTo(small.getAccountId()));
        assertThat(smallTransfers).extracting(AccountTx::getAmount)
                .containsExactly((long) -smallTransferAmount, (long) largeTransferAmount);
        assertThat(largeTransfers).extracting(AccountTx::getAmount)
                .containsExactly((long) smallTransferAmount, (long) -largeTransferAmount);
    }

    private Account saveAndDeposit(int depositAmount){
        String accountNo = accountService.open(
                new OpenAccountRequest(UUID.randomUUID().toString().substring(0, 20)));
        accountService.deposit(accountNo, new DepositRequest(depositAmount));
        return accountMapper.findByAccountNo(accountNo)
                .orElseThrow(IllegalStateException::new);
    }

}
