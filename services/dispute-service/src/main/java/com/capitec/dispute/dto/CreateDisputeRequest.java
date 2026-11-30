package com.capitec.dispute.dto;

import com.capitec.dispute.model.DisputeReasonCode;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateDisputeRequest(
        @NotNull(message = "Transaction ID is required")
        UUID transactionId,

        @NotNull(message = "Dispute reason code is required")
        DisputeReasonCode reasonCode,

        @NotBlank(message = "Dispute description is required")
        @Size(min = 10, max = 2000, message = "Description must be between 10 and 2000 characters")
        String description,

        @Positive(message = "Disputed amount must be greater than zero")
        BigDecimal disputedAmount // Optional: defaults to full transaction amount if omitted
) {}
