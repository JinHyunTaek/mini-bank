package com.ht.mini_bank.accounts;

import static com.ht.mini_bank.accounts.error.AccountErrorCode.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.*;
import static org.mockito.Mockito.*;

import com.ht.mini_bank.accounts.domain.Account;
import com.ht.mini_bank.accounts.domain.ProductType;
import com.ht.mini_bank.accounts.dto.OpenAccountRequest;
import com.ht.mini_bank.accounts.dto.TransferRequest;
import com.ht.mini_bank.accounts.mapper.AccountMapper;
import com.ht.mini_bank.accounts.service.AccountNoGenerator;
import com.ht.mini_bank.accounts.service.AccountService;
import com.ht.mini_bank.global.exception.BusinessException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.util.Optional;

@ExtendWith(MockitoExtension.class)
public class AccountServiceTest {

    @Mock private AccountMapper accountMapper;
    @Spy private AccountNoGenerator accountNoGenerator;

    @InjectMocks private AccountService accountService;

    // 중복 1회 후 재시도해서 성공
    // 3회 연속 중복이면 예외
    // 없는 계좌면 ACCOUNT_NOT_FOUND
    // 생성된 번호가 100으로 시작하고 20자리

    @Test
    void 정상_개설시_실제_생성기로_만든_번호_반환() {
        // 스텁 없음 → 실제 generateAccountNo() 동작
        String accountNo = accountService.open(new OpenAccountRequest("owner123"));

        assertThat(accountNo).startsWith("100").hasSize(20);
        verify(accountMapper, times(1)).insert(any());
    }

    @Test
    void 계좌두개insert시_서로다른accountId() {
        String accountNo1 = accountService.open(new OpenAccountRequest("owner123"));
        String accountNo2 = accountService.open(new OpenAccountRequest("owner123"));

        assertThat(accountNo1).isNotEqualTo(accountNo2);
    }

    @Test
    void 계좌번호생성_중복1회인경우_재시도성공() {
        // given
        String owner = "owner123";
        String existingAccountNo = "1000000";
        String newAccountNo = "10000001";
        OpenAccountRequest request = new OpenAccountRequest(owner);
        willReturn(existingAccountNo, newAccountNo).given(accountNoGenerator).generateAccountNo();
        willThrow(DuplicateKeyException.class)
                .given(accountMapper)
                .insert(argThat(a -> a.getAccountNo().equals(existingAccountNo)));
        // when
        String accountNo = accountService.open(request);

        // then
        verify(accountMapper, times(2)).insert(any());
        assertThat(accountNo).isEqualTo(newAccountNo);
    }

    @Test
    void 계좌번호생성_중복3회인경우_IllegalStateException예외발생() {
        // given
        String owner = "owner123";
        String existingAccountNo = "1000000";
        OpenAccountRequest request = new OpenAccountRequest(owner);
        willReturn(existingAccountNo).given(accountNoGenerator).generateAccountNo();
        given(accountNoGenerator.generateAccountNo()).willReturn(existingAccountNo);
        willThrow(DuplicateKeyException.class)
                .given(accountMapper)
                .insert(argThat(a -> a.getAccountNo().equals(existingAccountNo)));
        // when
        assertThatThrownBy(() -> accountService.open(request))
                .isInstanceOf(IllegalStateException.class);
        verify(accountMapper, times(3)).insert(any());
    }

    @Test
    void 같은계좌이체시_SAME_ACCOUNT_TRANSFER예외발생() {
        String accountNo = "1000000";
        assertThatThrownBy(() ->
                        accountService.transfer(new TransferRequest(accountNo, accountNo, 1_000)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(SAME_ACCOUNT_TRANSFER);
    }

    @ParameterizedTest(name = "from 활성={0}")
    @ValueSource(booleans = {true, false})
    void 송수신계좌_하나라도_비활성화상태면_ACCOUNT_NOT_ACTIVE예외발생(boolean fromActive) {
        String fromNo = "1000000";
        String toNo = "1000001";
        Account from = Account.open(fromNo, "owner123");
        Account to = Account.open(toNo, "owner123");
        if (fromActive) {
            to.close();
        } else {
            from.close();
        }
        given(accountMapper.findByAccountNoForUpdate(fromNo)).willReturn(Optional.of(from));
        given(accountMapper.findByAccountNoForUpdate(toNo)).willReturn(Optional.of(to));
        assertThatThrownBy(() -> accountService.transfer(new TransferRequest(fromNo, toNo, 1_000)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ACCOUNT_NOT_ACTIVE);
        verify(accountMapper, never()).plusBalance(anyString(), anyLong());
    }

    @Test
    void 없는계좌조회시_ACCOUNT_NOT_FOUND예외발생() {
        String accountNo = "1000000";
        given(accountMapper.findByAccountNo(accountNo)).willReturn(Optional.empty());
        assertThatThrownBy(() -> accountService.detail(accountNo))
                .isInstanceOf(BusinessException.class)
                .hasMessage(ACCOUNT_NOT_FOUND.message());
    }

    @Test
    void 요청한_상품_종류로_계좌를_저장한다() {
        accountService.open(new OpenAccountRequest("owner123", ProductType.PARKING));

        verify(accountMapper).insert(argThat(a -> a.getProductType() == ProductType.PARKING));
    }
}
