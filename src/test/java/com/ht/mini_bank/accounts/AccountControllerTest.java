package com.ht.mini_bank.accounts;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ht.mini_bank.accounts.controller.AccountController;
import com.ht.mini_bank.accounts.domain.AccountStatus;
import com.ht.mini_bank.accounts.domain.ProductType;
import com.ht.mini_bank.accounts.dto.AccountDetail;
import com.ht.mini_bank.accounts.dto.DepositRequest;
import com.ht.mini_bank.accounts.dto.DepositResponse;
import com.ht.mini_bank.accounts.dto.OpenAccountRequest;
import com.ht.mini_bank.accounts.dto.TransferRequest;
import com.ht.mini_bank.accounts.error.AccountErrorCode;
import com.ht.mini_bank.accounts.service.AccountService;
import com.ht.mini_bank.global.exception.BusinessException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.Map;

@WebMvcTest(AccountController.class)
public class AccountControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired JsonMapper jsonMapper;
    @MockitoBean AccountService accountService;

    // 없는 계좌 404, 이름 비면 400
    @Test
    void 계좌번호조회_실패시_404예외() throws Exception {
        given(accountService.detail("1010000"))
                .willThrow(new BusinessException(AccountErrorCode.ACCOUNT_NOT_FOUND));

        mockMvc.perform(get("/accounts/1010000")).andExpect(status().isNotFound());
    }

    @Test
    void 계좌번호조회_성공시_OK() throws Exception {
        String accountNo = "1010000";
        AccountDetail accountDetail =
                new AccountDetail(
                        accountNo, "owner", AccountStatus.ACTIVE, 0L, LocalDateTime.now());
        given(accountService.detail(accountNo)).willReturn(accountDetail);

        mockMvc.perform(get("/accounts/1010000")).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "김", " 김", "김 ", " 김 ", "  ", " ", "aaaaaaaaaaaaaaaaaaaaa"})
    void owner_사이즈매칭_안되면_400예외(String owner) throws Exception {
        openAccount(Map.of("owner", owner)).andExpect(status().isBadRequest());
    }

    @Test
    void owner_누락시_400() throws Exception {
        openAccount(Map.of()).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"김김", " 김김 ", "aaaaaaaaaaaaaaaaaaaa", "aaaaaaaaaaaaaaaaaaa"})
    void owner_사이즈매칭_되면_정상(String owner) throws Exception {
        openAccount(Map.of("owner", owner)).andExpect(status().isCreated());
    }

    // ===== 입금 POST /accounts/{accountNo}/deposits =====

    private static final String ACCOUNT_NO = "10012345678901234567";
    private static final String OTHER_NO = "10098765432109876543";

    @ParameterizedTest
    @ValueSource(longs = {0, -1, -1000})
    void 입금_금액이_1미만이면_400_VALIDATION_FAILED(long amount) throws Exception {
        deposit(ACCOUNT_NO, Map.of("amount", amount))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"));
        verifyNoInteractions(accountService);
    }

    @Test
    void 입금_amount_누락시_400() throws Exception {
        deposit(ACCOUNT_NO, Map.of())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").exists());
        verifyNoInteractions(accountService);
    }

    @Test
    void 입금_amount가_숫자가_아니면_400() throws Exception {
        deposit(ACCOUNT_NO, Map.of("amount", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST_BODY"));
        verifyNoInteractions(accountService);
    }

    @Test
    void 입금_본문이_깨진_JSON이면_400() throws Exception {
        mockMvc.perform(
                        post("/accounts/{no}/deposits", ACCOUNT_NO)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST_BODY"));
        verifyNoInteractions(accountService);
    }

    @Test
    void 입금_없는계좌면_404_ACCOUNT_NOT_FOUND() throws Exception {
        given(accountService.deposit(any(), any(DepositRequest.class)))
                .willThrow(new BusinessException(AccountErrorCode.ACCOUNT_NOT_FOUND));

        deposit(ACCOUNT_NO, Map.of("amount", 1000))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("ACCOUNT_NOT_FOUND"));
    }

    @Test
    void 입금_비활성계좌면_409_ACCOUNT_NOT_ACTIVE() throws Exception {
        given(accountService.deposit(any(), any(DepositRequest.class)))
                .willThrow(new BusinessException(AccountErrorCode.ACCOUNT_NOT_ACTIVE));

        deposit(ACCOUNT_NO, Map.of("amount", 1000))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ACCOUNT_NOT_ACTIVE"));
    }

    @Test
    void 입금_성공시_201과_응답본문() throws Exception {
        given(accountService.deposit(any(), any(DepositRequest.class)))
                .willReturn(new DepositResponse(ACCOUNT_NO, 1000L, 7L));

        deposit(ACCOUNT_NO, Map.of("amount", 1000))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountNo").value(ACCOUNT_NO))
                .andExpect(jsonPath("$.amount").value(1000))
                .andExpect(jsonPath("$.transactionId").value(7));
    }

    // ===== 이체 POST /accounts/transfers =====

    @ParameterizedTest
    @CsvSource(
            value = {
                "'',   10098765432109876543, 1000",
                "' ',  10098765432109876543, 1000",
                "10012345678901234567, '',   1000",
                "10012345678901234567, ' ',  1000",
            })
    void 이체_계좌번호가_공백이면_400_VALIDATION_FAILED(String fromNo, String toNo, long amount)
            throws Exception {
        transfer(Map.of("fromNo", fromNo, "toNo", toNo, "amount", amount))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"));
        verifyNoInteractions(accountService);
    }

    @Test
    void 이체_계좌번호_누락시_400_VALIDATION_FAILED() throws Exception {
        transfer(Map.of("toNo", OTHER_NO, "amount", 1000))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"));
        transfer(Map.of("fromNo", ACCOUNT_NO, "amount", 1000))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"));
        verifyNoInteractions(accountService);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void 이체_금액이_1미만이면_400_VALIDATION_FAILED(long amount) throws Exception {
        transfer(Map.of("fromNo", ACCOUNT_NO, "toNo", OTHER_NO, "amount", amount))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"));
        verifyNoInteractions(accountService);
    }

    @Test
    void 이체_없는계좌면_404_ACCOUNT_NOT_FOUND() throws Exception {
        willThrow(new BusinessException(AccountErrorCode.ACCOUNT_NOT_FOUND))
                .given(accountService)
                .transfer(any(TransferRequest.class));

        transfer(Map.of("fromNo", ACCOUNT_NO, "toNo", OTHER_NO, "amount", 1000))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("ACCOUNT_NOT_FOUND"));
    }

    @Test
    void 이체_잔액부족이면_409_BALANCE_INSUFFICIENT() throws Exception {
        willThrow(new BusinessException(AccountErrorCode.BALANCE_INSUFFICIENT))
                .given(accountService)
                .transfer(any(TransferRequest.class));

        transfer(Map.of("fromNo", ACCOUNT_NO, "toNo", OTHER_NO, "amount", 1000))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("BALANCE_INSUFFICIENT"));
    }

    @Test
    void 이체_비활성계좌면_409_ACCOUNT_NOT_ACTIVE() throws Exception {
        willThrow(new BusinessException(AccountErrorCode.ACCOUNT_NOT_ACTIVE))
                .given(accountService)
                .transfer(any(TransferRequest.class));

        transfer(Map.of("fromNo", ACCOUNT_NO, "toNo", OTHER_NO, "amount", 1000))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ACCOUNT_NOT_ACTIVE"));
    }

    @Test
    void 이체_같은계좌면_409_SAME_ACCOUNT_TRANSFER() throws Exception {
        willThrow(new BusinessException(AccountErrorCode.SAME_ACCOUNT_TRANSFER))
                .given(accountService)
                .transfer(any(TransferRequest.class));

        transfer(Map.of("fromNo", ACCOUNT_NO, "toNo", ACCOUNT_NO, "amount", 1000))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("SAME_ACCOUNT_TRANSFER"));
    }

    @Test
    void 이체_성공시_201_본문없음() throws Exception {
        transfer(Map.of("fromNo", ACCOUNT_NO, "toNo", OTHER_NO, "amount", 1000))
                .andExpect(status().isCreated())
                .andExpect(
                        org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                                .string(""));
    }

    private ResultActions deposit(String accountNo, Map<String, Object> body) throws Exception {
        return mockMvc.perform(
                post("/accounts/{no}/deposits", accountNo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(body)));
    }

    private ResultActions transfer(Map<String, Object> body) throws Exception {
        return mockMvc.perform(
                post("/accounts/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(body)));
    }

    private ResultActions openAccount(Map<String, Object> body) throws Exception {
        return mockMvc.perform(
                post("/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(body)));
    }

    // ===== 개설 상품 종류 =====

    @Test
    void productType을_생략하면_NORMAL로_개설한다() throws Exception {
        openAccount(Map.of("owner", "김김")).andExpect(status().isCreated());

        verify(accountService).open(new OpenAccountRequest("김김", ProductType.NORMAL));
    }

    @Test
    void productType이_PARKING이면_PARKING으로_개설한다() throws Exception {
        openAccount(Map.of("owner", "김김", "productType", "PARKING"))
                .andExpect(status().isCreated());

        verify(accountService).open(new OpenAccountRequest("김김", ProductType.PARKING));
    }

    @Test
    void 알_수_없는_productType이면_400_INVALID_REQUEST_BODY() throws Exception {
        openAccount(Map.of("owner", "김김", "productType", "SAVINGS"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST_BODY"));
        verifyNoInteractions(accountService);
    }
}
