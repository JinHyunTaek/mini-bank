package com.ht.mini_bank.accounts.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record DepositRequest(
        @Min(value = 1) long amount
) {
}
