package com.capitec.dispute.dto;

import java.util.List;

public record DisputeMetadataResponse(
        List<EnumOption> reasonCodes,
        List<EnumOption> statuses
) {}
