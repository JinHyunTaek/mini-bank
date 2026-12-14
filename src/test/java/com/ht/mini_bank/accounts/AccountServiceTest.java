package com.ht.mini_bank.accounts;

import com.ht.mini_bank.accounts.dto.OpenAccountRequest;
import com.ht.mini_bank.accounts.mapper.AccountMapper;
import com.ht.mini_bank.accounts.service.AccountNoGenerator;
import com.ht.mini_bank.accounts.service.AccountService;
import com.ht.mini_bank.global.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.util.Optional;

import static com.ht.mini_bank.accounts.error.AccountErrorCode.ACCOUNT_NOT_FOUND;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AccountServiceTest {

    @Mock
    private AccountMapper accountMapper;
    @Spy
    private AccountNoGenerator accountNoGenerator;

    @InjectMocks
    private AccountService accountService;

    /**
     * 중복 1회 후 재시도해서 성공
     * 3회 연속 중복이면 예외
     * 없는 계좌면 ACCOUNT_NOT_FOUND
     * 생성된 번호가 100으로 시작하고 20자리
     */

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
    void 계좌번호생성_중복1회인경우_재시도성공(){
        // given
        String owner = "owner123";
        String existingAccountNo = "1000000";
        String newAccountNo = "10000001";
        OpenAccountRequest request = new OpenAccountRequest(owner);
        willReturn(existingAccountNo, newAccountNo).given(accountNoGenerator).generateAccountNo();
        willThrow(DuplicateKeyException.class).given(accountMapper)
                .insert(argThat(a -> a.getAccountNo().equals(existingAccountNo)));
        // when
        String accountNo = accountService.open(request);

        // then
        verify(accountMapper, times(2)).insert(any());
        assertThat(accountNo).isEqualTo(newAccountNo);
    }

    @Test
    void 계좌번호생성_중복3회인경우_IllegalStateException예외발생(){
        // given
        String owner = "owner123";
        String existingAccountNo = "1000000";
        OpenAccountRequest request = new OpenAccountRequest(owner);
        willReturn(existingAccountNo).given(accountNoGenerator).generateAccountNo();
        given(accountNoGenerator.generateAccountNo()).willReturn(existingAccountNo);
        willThrow(DuplicateKeyException.class).given(accountMapper)
                .insert(argThat(a -> a.getAccountNo().equals(existingAccountNo)));
        // when
        assertThatThrownBy(() -> accountService.open(request))
                .isInstanceOf(IllegalStateException.class);
        verify(accountMapper, times(3)).insert(any());
    }

    @Test
    void 없는계좌조회시_ACCOUNT_NOT_FOUND예외발생(){
        String accountNo = "1000000";
        given(accountMapper.findByAccountNo(accountNo)).willReturn(Optional.empty());
        assertThatThrownBy(() -> accountService.detail(accountNo))
                .isInstanceOf(BusinessException.class)
                .hasMessage(ACCOUNT_NOT_FOUND.message());
    }

}
