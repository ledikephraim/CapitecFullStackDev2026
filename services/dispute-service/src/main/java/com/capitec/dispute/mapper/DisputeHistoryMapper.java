package com.capitec.dispute.mapper;

import com.capitec.dispute.dto.DisputeHistoryResponse;
import com.capitec.dispute.model.DisputeStatusHistoryEntity;
import org.springframework.stereotype.Component;

@Component
public class DisputeHistoryMapper {

    public DisputeHistoryResponse toResponse(
            DisputeStatusHistoryEntity entity,
            boolean maskStaffIdentity) {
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
