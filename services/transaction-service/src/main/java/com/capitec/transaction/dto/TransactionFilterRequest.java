package com.capitec.transaction.dto;

import com.capitec.transaction.model.MerchantCategory;
import com.capitec.transaction.model.TransactionStatus;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.Instant;
import java.util.UUID;

public record TransactionFilterRequest(
        UUID accountId,
        String search,
        MerchantCategory category,
        TransactionStatus status,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fromDate,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant toDate
) {}
