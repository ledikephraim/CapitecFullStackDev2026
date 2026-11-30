package com.capitec.dispute.dto;

import java.util.List;

public record DisputeDetailResponse(
        DisputeResponse dispute,
        List<DisputeHistoryResponse> history
) {}
