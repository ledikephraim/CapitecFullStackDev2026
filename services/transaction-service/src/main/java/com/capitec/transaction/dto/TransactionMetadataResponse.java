package com.capitec.transaction.dto;

import java.util.List;

public record TransactionMetadataResponse(
        List<EnumOption> statuses,
        List<EnumOption> categories,
        List<EnumOption> accountTypes
) {}
