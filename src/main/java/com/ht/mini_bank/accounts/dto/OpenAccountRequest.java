package com.ht.mini_bank.accounts.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OpenAccountRequest(
        @NotBlank @Size(min = 2, max = 20) String owner
) {
    public OpenAccountRequest {
        if (owner != null) owner = owner.strip();
    }
}
