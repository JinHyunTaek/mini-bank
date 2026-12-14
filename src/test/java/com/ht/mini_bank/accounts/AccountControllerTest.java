package com.ht.mini_bank.accounts;

import com.ht.mini_bank.accounts.controller.AccountController;
import com.ht.mini_bank.accounts.domain.AccountStatus;
import com.ht.mini_bank.accounts.dto.AccountDetail;
import com.ht.mini_bank.accounts.error.AccountErrorCode;
import com.ht.mini_bank.accounts.service.AccountService;
import com.ht.mini_bank.global.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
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

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AccountController.class)
public class AccountControllerTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    JsonMapper jsonMapper;
    @MockitoBean
    AccountService accountService;

    // 없는 계좌 404, 이름 비면 400
    @Test
    void 계좌번호조회_실패시_404예외() throws Exception {
        given(accountService.detail("1010000"))
                .willThrow(new BusinessException(AccountErrorCode.ACCOUNT_NOT_FOUND));

        mockMvc.perform(get("/accounts/1010000"))
                .andExpect(status().isNotFound());
    }

    @Test
    void 계좌번호조회_성공시_OK() throws Exception {
        String accountNo = "1010000";
        AccountDetail accountDetail = new AccountDetail(
                accountNo,
                "owner",
                AccountStatus.ACTIVE,
                0L,
                LocalDateTime.now());
        given(accountService.detail(accountNo)).willReturn(accountDetail);

        mockMvc.perform(get("/accounts/1010000"))
                .andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"","김"," 김","김 "," 김 ","  "," ","aaaaaaaaaaaaaaaaaaaaa"})
    void owner_사이즈매칭_안되면_400예외(String owner)  throws Exception {
        openAccount(Map.of("owner", owner))
                .andExpect(status().isBadRequest());
    }

    @Test
    void owner_누락시_400() throws Exception {
        openAccount(Map.of()).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"김김"," 김김 ","aaaaaaaaaaaaaaaaaaaa","aaaaaaaaaaaaaaaaaaa"})
    void owner_사이즈매칭_되면_정상(String owner) throws Exception {
        openAccount(Map.of("owner", owner))
                .andExpect(status().isCreated());
    }

    private ResultActions openAccount(Map<String, Object> body) throws Exception {
        return mockMvc.perform(post("/accounts")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(body)));
    }

}
