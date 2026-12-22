package com.ht.mini_bank.accounts.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record TransferRequest(
        @NotBlank String fromNo,
        @NotBlank String toNo,
        @Min(1) long amount
) {
}
