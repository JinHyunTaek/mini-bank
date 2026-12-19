package com.ht.mini_bank.accounts.controller;

import com.ht.mini_bank.accounts.dto.*;
import com.ht.mini_bank.accounts.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/accounts")
public class AccountController {

    private final AccountService accountService;

    @PostMapping
    public ResponseEntity<String> open(@Valid @RequestBody OpenAccountRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(accountService.open(request));
    }

    @GetMapping("/{accountNo}")
    public ResponseEntity<AccountDetail> getAccount(@PathVariable String accountNo) {
        return ResponseEntity.ok().body(accountService.detail(accountNo));
    }

    @PostMapping("/{accountNo}/deposits")
    public ResponseEntity<DepositResponse> deposit(
            @PathVariable String accountNo,
            @Valid @RequestBody DepositRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(accountService.deposit(accountNo, request));
    }

    @PostMapping("/transfers")
    public ResponseEntity<Void> transfer(
            @Valid @RequestBody TransferRequest request
    ){
        accountService.transfer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(null);
    }

}
