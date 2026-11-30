package com.capitec.dispute.dto;

import com.capitec.dispute.model.DisputeReasonCode;
import com.capitec.dispute.model.DisputeStatus;

public record DisputeFilterRequest(
        DisputeStatus status,
        DisputeReasonCode reasonCode,
        String search,
        Boolean unassigned,
        Boolean assignedToMe
) {}
