package com.capitec.dispute.service;

import com.capitec.dispute.client.TransactionServiceClient;
import com.capitec.dispute.dto.CreateDisputeRequest;
import com.capitec.dispute.dto.DisputeDetailResponse;
import com.capitec.dispute.dto.DisputeFilterRequest;
import com.capitec.dispute.dto.DisputeMetadataResponse;
import com.capitec.dispute.dto.DisputeResponse;
import com.capitec.dispute.dto.EnumOption;
import com.capitec.dispute.dto.TransactionDetailsResponse;
import com.capitec.dispute.dto.UpdateDisputeStatusRequest;
import com.capitec.dispute.event.DisputeEventPublisher;
import com.capitec.dispute.exception.DuplicateDisputeException;
import com.capitec.dispute.exception.InvalidDisputeOperationException;
import com.capitec.dispute.exception.ResourceNotFoundException;
import com.capitec.dispute.mapper.DisputeHistoryMapper;
import com.capitec.dispute.mapper.DisputeMapper;
import com.capitec.dispute.model.DisputeEntity;
import com.capitec.dispute.model.DisputeReasonCode;
import com.capitec.dispute.model.DisputeStatus;
import com.capitec.dispute.model.DisputeStatusHistoryEntity;
import com.capitec.dispute.repo.DisputeRepository;
import com.capitec.dispute.repo.DisputeStatusHistoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DisputeServiceTests {

    private final DisputeRepository disputeRepository = mock(DisputeRepository.class);
    private final DisputeStatusHistoryRepository historyRepository = mock(DisputeStatusHistoryRepository.class);
    private final TransactionServiceClient transactionServiceClient = mock(TransactionServiceClient.class);
    private final DisputeEventPublisher eventPublisher = mock(DisputeEventPublisher.class);

    private DisputeService disputeService;

    @BeforeEach
    void setUp() {
        disputeService = new DisputeService(
                disputeRepository,
                historyRepository,
                transactionServiceClient,
                eventPublisher,
                new DisputeMapper(new DisputeHistoryMapper()));
    }

    @Test
    void createsDisputeWithNormalizedKeyAndRecordsHistory() {
        UUID customerId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();
        TransactionDetailsResponse transaction = transaction(transactionId, customerId, "POSTED");
        CreateDisputeRequest request = request(transactionId, null);
        when(disputeRepository.existsByTransactionId(transactionId)).thenReturn(false);
        when(transactionServiceClient.getTransaction(transactionId, "access-token")).thenReturn(transaction);
        when(disputeRepository.nextDisputeReferenceNumber()).thenReturn(42L);
        when(disputeRepository.save(any(DisputeEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DisputeResponse response = disputeService.createDispute(
                customerId,
                "alice",
                "access-token",
                "  request-123  ",
                request);

        ArgumentCaptor<DisputeEntity> disputeCaptor = ArgumentCaptor.forClass(DisputeEntity.class);
        verify(disputeRepository).save(disputeCaptor.capture());
        DisputeEntity saved = disputeCaptor.getValue();
        assertEquals(customerId, saved.getCustomerId());
        assertEquals(transactionId, saved.getTransactionId());
        assertEquals(transaction.accountId(), saved.getAccountId());
        assertEquals(new BigDecimal("125.50"), saved.getDisputedAmount());
        assertEquals("request-123", saved.getIdempotencyKey());
        assertEquals("Unauthorized purchase", saved.getDescription());
        assertTrue(saved.getDisputeReference().matches("DSP-\\d{4}-000042"));
        assertEquals(saved.getId(), response.id());
        assertEquals(DisputeStatus.SUBMITTED, response.status());
        assertNull(response.assignedAgentId());

        ArgumentCaptor<DisputeStatusHistoryEntity> historyCaptor =
                ArgumentCaptor.forClass(DisputeStatusHistoryEntity.class);
        verify(historyRepository).save(historyCaptor.capture());
        DisputeStatusHistoryEntity history = historyCaptor.getValue();
        assertEquals(saved.getId(), history.getDisputeId());
        assertNull(history.getFromStatus());
        assertEquals(DisputeStatus.SUBMITTED, history.getToStatus());
        assertEquals(customerId, history.getChangedById());
        assertEquals("alice", history.getChangedByUsername());
        assertEquals("CUSTOMER", history.getChangedByRole());
        verify(eventPublisher).publishDisputeCreated(saved);
    }

    @Test
    void returnsExistingDisputeForIdempotentRetry() {
        UUID customerId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();
        DisputeEntity existing = dispute(UUID.randomUUID(), customerId);
        existing.setAssignedAgentId(UUID.randomUUID());
        existing.setAssignedAgentUsername("agent.one");
        when(disputeRepository.findByCustomerIdAndIdempotencyKey(customerId, "request-123"))
                .thenReturn(Optional.of(existing));

        DisputeResponse response = disputeService.createDispute(
                customerId,
                "alice",
                "access-token",
                " request-123 ",
                request(transactionId, null));

        assertEquals(existing.getId(), response.id());
        assertNull(response.assignedAgentId());
        assertEquals("Capitec Dispute Specialist", response.assignedAgentUsername());
        verify(disputeRepository, never()).existsByTransactionId(any(UUID.class));
        verify(transactionServiceClient, never()).getTransaction(any(UUID.class), any());
        verify(disputeRepository, never()).save(any(DisputeEntity.class));
    }

    @Test
    void rejectsAnotherDisputeForAlreadyDisputedTransaction() {
        UUID customerId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();
        when(disputeRepository.existsByTransactionId(transactionId)).thenReturn(true);

        assertThrows(
                DuplicateDisputeException.class,
                () -> disputeService.createDispute(
                        customerId,
                        "alice",
                        "access-token",
                        null,
                        request(transactionId, null)));

        verify(transactionServiceClient, never()).getTransaction(any(UUID.class), any());
        verify(disputeRepository, never()).save(any(DisputeEntity.class));
    }

    @Test
    void rejectsTransactionThatIsNotPosted() {
        UUID customerId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();
        when(disputeRepository.existsByTransactionId(transactionId)).thenReturn(false);
        when(transactionServiceClient.getTransaction(transactionId, "access-token"))
                .thenReturn(transaction(transactionId, customerId, "PENDING"));

        InvalidDisputeOperationException exception = assertThrows(
                InvalidDisputeOperationException.class,
                () -> disputeService.createDispute(
                        customerId,
                        "alice",
                        "access-token",
                        null,
                        request(transactionId, null)));

        assertTrue(exception.getMessage().contains("Only POSTED transactions can be disputed"));
        verify(disputeRepository, never()).save(any(DisputeEntity.class));
    }

    @Test
    void rejectsDisputedAmountGreaterThanTransactionAmount() {
        UUID customerId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();
        when(disputeRepository.existsByTransactionId(transactionId)).thenReturn(false);
        when(transactionServiceClient.getTransaction(transactionId, "access-token"))
                .thenReturn(transaction(transactionId, customerId, "POSTED"));

        assertThrows(
                InvalidDisputeOperationException.class,
                () -> disputeService.createDispute(
                        customerId,
                        "alice",
                        "access-token",
                        null,
                        request(transactionId, new BigDecimal("125.51"))));

        verify(disputeRepository, never()).save(any(DisputeEntity.class));
    }

    @Test
    void returnsCustomerDisputesNewestFirstAndMasksAgentIdentity() {
        UUID customerId = UUID.randomUUID();
        DisputeEntity assigned = dispute(UUID.randomUUID(), customerId);
        assigned.setAssignedAgentId(UUID.randomUUID());
        assigned.setAssignedAgentUsername("agent.one");
        Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt"));
        when(disputeRepository.findAll(
                ArgumentMatchers.<Specification<DisputeEntity>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(assigned), pageable, 1));

        var response = disputeService.getCustomerDisputes(customerId, null, 0, 10);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(disputeRepository).findAll(
                ArgumentMatchers.<Specification<DisputeEntity>>any(), pageableCaptor.capture());
        assertEquals(Sort.Direction.DESC,
                pageableCaptor.getValue().getSort().getOrderFor("createdAt").getDirection());
        assertEquals(1, response.totalElements());
        assertNull(response.content().get(0).assignedAgentId());
        assertEquals("Capitec Dispute Specialist", response.content().get(0).assignedAgentUsername());
    }

    @Test
    void returnsAgentQueueOldestFirstAndShowsStaffIdentity() {
        UUID agentId = UUID.randomUUID();
        DisputeEntity assigned = dispute(UUID.randomUUID(), UUID.randomUUID());
        assigned.setAssignedAgentId(agentId);
        assigned.setAssignedAgentUsername("agent.one");
        Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "createdAt"));
        when(disputeRepository.findAll(
                ArgumentMatchers.<Specification<DisputeEntity>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(assigned), pageable, 1));

        var response = disputeService.getAgentQueue(agentId, new DisputeFilterRequest(null, null, null, null, true), 0, 10);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(disputeRepository).findAll(
                ArgumentMatchers.<Specification<DisputeEntity>>any(), pageableCaptor.capture());
        assertEquals(Sort.Direction.ASC,
                pageableCaptor.getValue().getSort().getOrderFor("createdAt").getDirection());
        assertEquals(agentId, response.content().get(0).assignedAgentId());
        assertEquals("agent.one", response.content().get(0).assignedAgentUsername());
    }

    @Test
    void returnsCustomerDetailWithStaffIdentityMasked() {
        UUID customerId = UUID.randomUUID();
        UUID disputeId = UUID.randomUUID();
        DisputeEntity assigned = dispute(disputeId, customerId);
        assigned.setAssignedAgentId(UUID.randomUUID());
        assigned.setAssignedAgentUsername("agent.one");
        DisputeStatusHistoryEntity history = history(disputeId, "AGENT", "agent.one");
        when(disputeRepository.findByIdAndCustomerId(disputeId, customerId)).thenReturn(Optional.of(assigned));
        when(historyRepository.findAllByDisputeIdOrderByChangedAtAsc(disputeId)).thenReturn(List.of(history));

        DisputeDetailResponse response = disputeService.getDisputeDetail(disputeId, customerId, false);

        assertNull(response.dispute().assignedAgentId());
        assertEquals("Capitec Dispute Specialist", response.dispute().assignedAgentUsername());
        assertEquals("Capitec Dispute Specialist", response.history().get(0).changedBy());
        verify(disputeRepository).findByIdAndCustomerId(disputeId, customerId);
        verify(disputeRepository, never()).findById(disputeId);
    }

    @Test
    void claimsSubmittedDisputeAndRecordsStatusChange() {
        UUID disputeId = UUID.randomUUID();
        UUID agentId = UUID.randomUUID();
        DisputeEntity dispute = dispute(disputeId, UUID.randomUUID());
        when(disputeRepository.findById(disputeId)).thenReturn(Optional.of(dispute));
        when(disputeRepository.saveAndFlush(dispute)).thenReturn(dispute);
        when(historyRepository.findAllByDisputeIdOrderByChangedAtAsc(disputeId)).thenReturn(List.of());

        DisputeDetailResponse response = disputeService.claimDispute(disputeId, agentId, "agent.one");

        assertEquals(DisputeStatus.UNDER_REVIEW, dispute.getStatus());
        assertEquals(agentId, dispute.getAssignedAgentId());
        assertEquals("agent.one", dispute.getAssignedAgentUsername());
        assertEquals(DisputeStatus.UNDER_REVIEW, response.dispute().status());
        ArgumentCaptor<DisputeStatusHistoryEntity> historyCaptor =
                ArgumentCaptor.forClass(DisputeStatusHistoryEntity.class);
        verify(historyRepository).save(historyCaptor.capture());
        assertEquals(DisputeStatus.SUBMITTED, historyCaptor.getValue().getFromStatus());
        assertEquals(DisputeStatus.UNDER_REVIEW, historyCaptor.getValue().getToStatus());
        verify(eventPublisher).publishStatusChanged(
                dispute, DisputeStatus.SUBMITTED, DisputeStatus.UNDER_REVIEW, "Claimed for investigation by agent.one");
    }

    @Test
    void preventsAnotherAgentFromUnclaimingDispute() {
        UUID disputeId = UUID.randomUUID();
        DisputeEntity dispute = dispute(disputeId, UUID.randomUUID());
        dispute.setStatus(DisputeStatus.UNDER_REVIEW);
        dispute.setAssignedAgentId(UUID.randomUUID());
        when(disputeRepository.findById(disputeId)).thenReturn(Optional.of(dispute));

        assertThrows(
                AccessDeniedException.class,
                () -> disputeService.unclaimDispute(disputeId, UUID.randomUUID(), "agent.two"));

        verify(disputeRepository, never()).saveAndFlush(any(DisputeEntity.class));
        verify(eventPublisher, never()).publishStatusChanged(any(), any(), any(), any());
    }

    @Test
    void unclaimsAssignedDisputeAndReturnsItToQueue() {
        UUID disputeId = UUID.randomUUID();
        UUID agentId = UUID.randomUUID();
        DisputeEntity dispute = dispute(disputeId, UUID.randomUUID());
        dispute.setStatus(DisputeStatus.UNDER_REVIEW);
        dispute.setAssignedAgentId(agentId);
        dispute.setAssignedAgentUsername("agent.one");
        when(disputeRepository.findById(disputeId)).thenReturn(Optional.of(dispute));
        when(disputeRepository.saveAndFlush(dispute)).thenReturn(dispute);
        when(historyRepository.findAllByDisputeIdOrderByChangedAtAsc(disputeId)).thenReturn(List.of());

        disputeService.unclaimDispute(disputeId, agentId, "agent.one");

        assertEquals(DisputeStatus.SUBMITTED, dispute.getStatus());
        assertNull(dispute.getAssignedAgentId());
        assertNull(dispute.getAssignedAgentUsername());
        verify(eventPublisher).publishStatusChanged(
                dispute,
                DisputeStatus.UNDER_REVIEW,
                DisputeStatus.SUBMITTED,
                "Released back to unassigned queue by agent.one");
    }

    @Test
    void approvesClaimedDisputeAndTrimsResolutionNotes() {
        UUID disputeId = UUID.randomUUID();
        UUID agentId = UUID.randomUUID();
        DisputeEntity dispute = dispute(disputeId, UUID.randomUUID());
        dispute.setStatus(DisputeStatus.UNDER_REVIEW);
        dispute.setAssignedAgentId(agentId);
        when(disputeRepository.findById(disputeId)).thenReturn(Optional.of(dispute));
        when(disputeRepository.saveAndFlush(dispute)).thenReturn(dispute);
        when(historyRepository.findAllByDisputeIdOrderByChangedAtAsc(disputeId)).thenReturn(List.of());

        DisputeDetailResponse response = disputeService.updateDisputeStatus(
                disputeId,
                agentId,
                "agent.one",
                new UpdateDisputeStatusRequest(DisputeStatus.APPROVED, "  Refund processed  "));

        assertEquals(DisputeStatus.APPROVED, dispute.getStatus());
        assertEquals("Refund processed", dispute.getResolutionNotes());
        assertEquals(DisputeStatus.APPROVED, response.dispute().status());
        verify(eventPublisher).publishStatusChanged(
                dispute, DisputeStatus.UNDER_REVIEW, DisputeStatus.APPROVED, "Refund processed");
    }

    @Test
    void returnsMetadataForEveryReasonAndStatus() {
        DisputeMetadataResponse metadata = disputeService.getMetadata();

        assertEquals(
                Arrays.stream(DisputeReasonCode.values())
                        .map(reason -> new EnumOption(reason.name(), reason.getLabel()))
                        .toList(),
                metadata.reasonCodes());
        assertEquals(
                Arrays.stream(DisputeStatus.values())
                        .map(status -> new EnumOption(status.name(), status.getLabel()))
                        .toList(),
                metadata.statuses());
    }

    private CreateDisputeRequest request(UUID transactionId, BigDecimal amount) {
        return new CreateDisputeRequest(
                transactionId,
                DisputeReasonCode.UNAUTHORIZED_TRANSACTION,
                "  Unauthorized purchase  ",
                amount);
    }

    private TransactionDetailsResponse transaction(UUID id, UUID customerId, String status) {
        return new TransactionDetailsResponse(
                id,
                UUID.randomUUID(),
                customerId,
                "TXN-1234567-123456",
                "Test merchant",
                "GROCERIES",
                new BigDecimal("125.50"),
                "ZAR",
                status,
                Instant.now());
    }

    private DisputeEntity dispute(UUID id, UUID customerId) {
        return DisputeEntity.builder()
                .id(id)
                .disputeReference("DSP-2026-000001")
                .transactionId(UUID.randomUUID())
                .accountId(UUID.randomUUID())
                .customerId(customerId)
                .merchantName("Test merchant")
                .transactionReference("TXN-1234567-123456")
                .disputedAmount(new BigDecimal("125.50"))
                .currency("ZAR")
                .reasonCode(DisputeReasonCode.UNAUTHORIZED_TRANSACTION)
                .description("Unauthorized purchase")
                .status(DisputeStatus.SUBMITTED)
                .build();
    }

    private DisputeStatusHistoryEntity history(UUID disputeId, String role, String username) {
        return DisputeStatusHistoryEntity.builder()
                .id(UUID.randomUUID())
                .disputeId(disputeId)
                .fromStatus(DisputeStatus.SUBMITTED)
                .toStatus(DisputeStatus.UNDER_REVIEW)
                .changedById(UUID.randomUUID())
                .changedByUsername(username)
                .changedByRole(role)
                .notes("Review started")
                .build();
    }
}
