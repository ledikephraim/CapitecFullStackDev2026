package com.capitec.dispute.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransactionDetailsResponse(
        UUID id,
        UUID accountId,
        UUID customerId,
        String referenceNumber,
        String merchantName,
        String merchantCategory,
        BigDecimal amount,
        String currency,
        String status,
        Instant transactionTimestamp
) {}
