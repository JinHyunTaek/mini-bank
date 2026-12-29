package com.ht.mini_bank.accounts.dto;

import com.ht.mini_bank.accounts.domain.ProductType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OpenAccountRequest(
        @NotBlank @Size(min = 2, max = 20) String owner, ProductType productType) {
    public OpenAccountRequest {
        if (owner != null) owner = owner.strip();
        if (productType == null) productType = ProductType.NORMAL;
    }

    public OpenAccountRequest(String owner) {
        this(owner, null);
    }
}
