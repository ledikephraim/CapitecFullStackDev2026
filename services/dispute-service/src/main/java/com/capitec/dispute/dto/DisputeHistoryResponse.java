package com.capitec.dispute.dto;

import com.capitec.dispute.model.DisputeStatus;

import java.time.Instant;
import java.util.UUID;

public record DisputeHistoryResponse(
        UUID id,
        DisputeStatus fromStatus,
        String fromStatusLabel,
        DisputeStatus toStatus,
        String toStatusLabel,
        String changedBy,
        String changedByRole,
        String notes,
        Instant changedAt
) {}
