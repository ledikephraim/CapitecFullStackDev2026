package com.capitec.dispute.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record DisputeCreatedEvent(
        UUID eventId,
        UUID disputeId,
        String disputeReference,
        UUID transactionId,
        UUID accountId,
        UUID customerId,
        String merchantName,
        BigDecimal disputedAmount,
        String currency,
        String reasonCode,
        Instant occurredAt
) {}
