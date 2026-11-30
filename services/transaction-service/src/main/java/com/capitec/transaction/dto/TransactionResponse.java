package com.capitec.transaction.dto;

import com.capitec.transaction.model.MerchantCategory;
import com.capitec.transaction.model.TransactionStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransactionResponse(
        UUID id,
        UUID accountId,
        UUID customerId,
        String referenceNumber,
        String merchantName,
        MerchantCategory merchantCategory,
        String merchantCategoryLabel,
        BigDecimal amount,
        String currency,
        TransactionStatus status,
        String statusLabel,
        Instant transactionTimestamp
) {
}
