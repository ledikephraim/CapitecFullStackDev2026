package com.capitec.dispute.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record DisputeStatusChangedEvent(
        UUID eventId,
        UUID disputeId,
        String disputeReference,
        UUID transactionId,
        UUID accountId,
        UUID customerId,
        String merchantName,
        BigDecimal disputedAmount,
        String currency,
        String fromStatus,
        String toStatus,
        String resolutionNotes,
        Instant occurredAt
) {}
