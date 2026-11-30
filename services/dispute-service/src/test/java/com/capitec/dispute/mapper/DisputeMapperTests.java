package com.capitec.dispute.mapper;

import com.capitec.dispute.dto.DisputeDetailResponse;
import com.capitec.dispute.dto.DisputeResponse;
import com.capitec.dispute.model.DisputeEntity;
import com.capitec.dispute.model.DisputeReasonCode;
import com.capitec.dispute.model.DisputeStatus;
import com.capitec.dispute.model.DisputeStatusHistoryEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class DisputeMapperTests {

    private DisputeMapper disputeMapper;

    @BeforeEach
    void setUp() {
        disputeMapper = new DisputeMapper(new DisputeHistoryMapper());
    }

    @Test
    void mapsDisputeFieldsAndReasonAndStatusLabels() {
        DisputeEntity dispute = dispute();

        DisputeResponse response = disputeMapper.toResponse(dispute, false);

        assertEquals(dispute.getId(), response.id());
        assertEquals(dispute.getDisputeReference(), response.disputeReference());
        assertEquals(dispute.getTransactionId(), response.transactionId());
        assertEquals(dispute.getAccountId(), response.accountId());
        assertEquals(dispute.getCustomerId(), response.customerId());
        assertEquals(dispute.getDisputedAmount(), response.disputedAmount());
        assertEquals(DisputeReasonCode.UNAUTHORIZED_TRANSACTION.getLabel(), response.reasonCodeLabel());
        assertEquals(DisputeStatus.SUBMITTED.getLabel(), response.statusLabel());
        assertNotNull(response.createdAt());
        assertNotNull(response.updatedAt());
    }

    @Test
    void masksAgentIdentityInDisputeAndHistoryForCustomer() {
        DisputeEntity dispute = dispute();
        DisputeStatusHistoryEntity history = history(dispute.getId());

        DisputeDetailResponse response = disputeMapper.toDetailResponse(dispute, List.of(history), true);

        assertNull(response.dispute().assignedAgentId());
        assertEquals("Capitec Dispute Specialist", response.dispute().assignedAgentUsername());
        assertEquals("Capitec Dispute Specialist", response.history().get(0).changedBy());
        assertNull(response.history().get(0).fromStatusLabel());
        assertEquals(DisputeStatus.UNDER_REVIEW.getLabel(), response.history().get(0).toStatusLabel());
    }

    @Test
    void preservesAgentIdentityForAgentView() {
        DisputeEntity dispute = dispute();
        DisputeStatusHistoryEntity history = history(dispute.getId());

        DisputeDetailResponse response = disputeMapper.toDetailResponse(dispute, List.of(history), false);

        assertEquals(dispute.getAssignedAgentId(), response.dispute().assignedAgentId());
        assertEquals("agent.one", response.dispute().assignedAgentUsername());
        assertEquals("agent.one", response.history().get(0).changedBy());
    }

    private DisputeEntity dispute() {
        return DisputeEntity.builder()
                .id(UUID.randomUUID())
                .disputeReference("DSP-2026-000001")
                .transactionId(UUID.randomUUID())
                .accountId(UUID.randomUUID())
                .customerId(UUID.randomUUID())
                .merchantName("Test merchant")
                .transactionReference("TXN-1234567-123456")
                .disputedAmount(new BigDecimal("125.50"))
                .currency("ZAR")
                .reasonCode(DisputeReasonCode.UNAUTHORIZED_TRANSACTION)
                .description("Unauthorized purchase")
                .status(DisputeStatus.SUBMITTED)
                .assignedAgentId(UUID.randomUUID())
                .assignedAgentUsername("agent.one")
                .resolutionNotes("Reviewing transaction")
                .build();
    }

    private DisputeStatusHistoryEntity history(UUID disputeId) {
        return DisputeStatusHistoryEntity.builder()
                .id(UUID.randomUUID())
                .disputeId(disputeId)
                .fromStatus(null)
                .toStatus(DisputeStatus.UNDER_REVIEW)
                .changedById(UUID.randomUUID())
                .changedByUsername("agent.one")
                .changedByRole("AGENT")
                .notes("Review started")
                .build();
    }
}
