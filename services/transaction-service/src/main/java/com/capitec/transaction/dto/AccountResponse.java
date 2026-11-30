package com.capitec.transaction.dto;

import com.capitec.transaction.model.AccountType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AccountResponse(
        UUID id,
        String accountNumber,
        AccountType accountType,
        String accountTypeLabel,
        String currency,
        BigDecimal currentBalance,
        Instant createdAt
) {
}
