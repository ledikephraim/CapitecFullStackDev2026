package com.capitec.dispute.dto;

import com.capitec.dispute.model.DisputeReasonCode;
import com.capitec.dispute.model.DisputeStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record DisputeResponse(
        UUID id,
        String disputeReference,
        UUID transactionId,
        UUID accountId,
        UUID customerId,
        String merchantName,
        String transactionReference,
        BigDecimal disputedAmount,
        String currency,
        DisputeReasonCode reasonCode,
        String reasonCodeLabel,
        String description,
        DisputeStatus status,
        String statusLabel,
        UUID assignedAgentId,
        String assignedAgentUsername,
        String resolutionNotes,
        Instant createdAt,
        Instant updatedAt
) {}
