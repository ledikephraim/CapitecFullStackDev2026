package com.capitec.dispute.dto;

import com.capitec.dispute.model.DisputeStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateDisputeStatusRequest(
        @NotNull(message = "Target status is required")
        DisputeStatus newStatus,

        @Size(max = 2000, message = "Resolution notes cannot exceed 2000 characters")
        String resolutionNotes
) {}
