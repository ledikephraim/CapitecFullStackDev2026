package com.capitec.dispute.dto;

import com.capitec.dispute.model.DisputeEntity;
import com.capitec.dispute.model.DisputeStatusHistoryEntity;

import java.util.List;

public record DisputeDetailResponse(
        DisputeResponse dispute,
        List<DisputeHistoryResponse> history
) {
    public static DisputeDetailResponse from(
            DisputeEntity dispute,
            List<DisputeStatusHistoryEntity> historyEntities,
            boolean maskStaffIdentity) {
        return new DisputeDetailResponse(
                DisputeResponse.from(dispute, maskStaffIdentity),
                historyEntities.stream()
                        .map(h -> DisputeHistoryResponse.from(h, maskStaffIdentity))
                        .toList()
        );
    }
}
