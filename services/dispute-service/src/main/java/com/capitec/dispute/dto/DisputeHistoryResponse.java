package com.capitec.dispute.dto;

import com.capitec.dispute.model.DisputeStatus;
import com.capitec.dispute.model.DisputeStatusHistoryEntity;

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
) {
    public static DisputeHistoryResponse from(DisputeStatusHistoryEntity entity, boolean maskStaffIdentity) {
        String actor = (maskStaffIdentity && "AGENT".equals(entity.getChangedByRole()))
                ? "Capitec Dispute Specialist"
                : entity.getChangedByUsername();

        return new DisputeHistoryResponse(
                entity.getId(),
                entity.getFromStatus(),
                entity.getFromStatus() != null ? entity.getFromStatus().getLabel() : null,
                entity.getToStatus(),
                entity.getToStatus().getLabel(),
                actor,
                entity.getChangedByRole(),
                entity.getNotes(),
                entity.getChangedAt()
        );
    }
}
