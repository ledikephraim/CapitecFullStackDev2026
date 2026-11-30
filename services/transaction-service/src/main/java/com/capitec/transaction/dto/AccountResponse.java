package com.capitec.transaction.dto;

import com.capitec.transaction.model.AccountEntity;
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
    public static AccountResponse from(AccountEntity entity) {
        return new AccountResponse(
                entity.getId(),
                entity.getAccountNumber(),
                entity.getAccountType(),
                entity.getAccountType().getLabel(),
                entity.getCurrency(),
                entity.getCurrentBalance(),
                entity.getCreatedAt()
        );
    }
}
