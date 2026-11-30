package com.capitec.transaction.dto;

import com.capitec.transaction.model.AccountType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record CreateAccountRequest(
        @NotNull(message = "Account type is required")
        AccountType accountType,

        @PositiveOrZero(message = "Initial deposit cannot be negative")
        @DecimalMax(value = "10000000.00", message = "Initial deposit exceeds maximum limit")
        BigDecimal initialDeposit
) {
    public BigDecimal resolvedInitialDeposit() {
        return initialDeposit != null ? initialDeposit : new BigDecimal("25000.00");
    }
}
