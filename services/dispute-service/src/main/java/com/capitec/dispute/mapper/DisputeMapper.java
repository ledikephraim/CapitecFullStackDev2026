package com.capitec.dispute.mapper;

import com.capitec.dispute.dto.DisputeDetailResponse;
import com.capitec.dispute.dto.DisputeResponse;
import com.capitec.dispute.model.DisputeEntity;
import com.capitec.dispute.model.DisputeStatusHistoryEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class DisputeMapper {

    private final DisputeHistoryMapper historyMapper;

    public DisputeResponse toResponse(DisputeEntity entity, boolean maskStaffIdentity) {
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

    public DisputeDetailResponse toDetailResponse(
            DisputeEntity dispute,
            List<DisputeStatusHistoryEntity> historyEntities,
            boolean maskStaffIdentity) {
        return new DisputeDetailResponse(
                toResponse(dispute, maskStaffIdentity),
                historyEntities.stream()
                        .map(history -> historyMapper.toResponse(history, maskStaffIdentity))
                        .toList()
        );
    }
}
