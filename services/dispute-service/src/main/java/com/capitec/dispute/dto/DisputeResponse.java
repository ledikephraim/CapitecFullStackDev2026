package com.capitec.dispute.dto;

import com.capitec.dispute.model.DisputeEntity;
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
) {
    public static DisputeResponse from(DisputeEntity entity, boolean maskStaffIdentity) {
        String agentDisplay = null;
        if (entity.getAssignedAgentId() != null) {
            agentDisplay = maskStaffIdentity
                    ? "Capitec Dispute Specialist"
                    : entity.getAssignedAgentUsername();
        }

        return new DisputeResponse(
                entity.getId(),
                entity.getDisputeReference(),
                entity.getTransactionId(),
                entity.getAccountId(),
                entity.getCustomerId(),
                entity.getMerchantName(),
                entity.getTransactionReference(),
                entity.getDisputedAmount(),
                entity.getCurrency(),
                entity.getReasonCode(),
                entity.getReasonCode().getLabel(),
                entity.getDescription(),
                entity.getStatus(),
                entity.getStatus().getLabel(),
                maskStaffIdentity ? null : entity.getAssignedAgentId(),
                agentDisplay,
                entity.getResolutionNotes(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
