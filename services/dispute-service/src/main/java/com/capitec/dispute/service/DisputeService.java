package com.capitec.dispute.service;

import com.capitec.dispute.client.TransactionServiceClient;
import com.capitec.dispute.dto.*;
import com.capitec.dispute.event.DisputeEventPublisher;
import com.capitec.dispute.exception.DuplicateDisputeException;
import com.capitec.dispute.exception.InvalidDisputeOperationException;
import com.capitec.dispute.exception.ResourceNotFoundException;
import com.capitec.dispute.mapper.DisputeMapper;
import com.capitec.dispute.model.*;
import com.capitec.dispute.repo.DisputeRepository;
import com.capitec.dispute.repo.DisputeSpecifications;
import com.capitec.dispute.repo.DisputeStatusHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.Year;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DisputeService {

    private static final int DISPUTE_WINDOW_DAYS = 60;
    private static final int MAX_PAGE_SIZE = 100;

    private final DisputeRepository disputeRepository;
    private final DisputeStatusHistoryRepository historyRepository;
    private final TransactionServiceClient transactionServiceClient;
    private final DisputeEventPublisher eventPublisher;
    private final DisputeMapper disputeMapper;

    @Transactional
    public DisputeResponse createDispute(
            UUID customerId,
            String customerUsername,
            String bearerToken,
            String idempotencyKey,
            CreateDisputeRequest request) {

        String normalizedKey = (idempotencyKey != null && !idempotencyKey.isBlank())
                ? idempotencyKey.trim()
                : null;

        // 1. Idempotency check: return existing dispute on duplicate client retry
        if (normalizedKey != null) {
            Optional<DisputeEntity> existing = disputeRepository
                    .findByCustomerIdAndIdempotencyKey(customerId, normalizedKey);
            if (existing.isPresent()) {
                log.info("Returning idempotent dispute {} for key {}",
                        existing.get().getDisputeReference(), normalizedKey);
                return disputeMapper.toResponse(existing.get(), true);
            }
        }

        // 2. Duplicate transaction guard
        if (disputeRepository.existsByTransactionId(request.transactionId())) {
            throw new DuplicateDisputeException(
                    "A dispute has already been submitted for transaction " + request.transactionId());
        }

        // 3. Synchronously verify transaction ownership, status, and amount via
        // transaction-service
        TransactionDetailsResponse tx = transactionServiceClient.getTransaction(
                request.transactionId(), bearerToken);

        validateTransactionEligibility(tx, customerId, request);

        BigDecimal disputedAmount = request.disputedAmount() != null
                ? request.disputedAmount()
                : tx.amount();

        String disputeRef = generateDisputeReference();
        UUID disputeId = UUID.randomUUID();

        DisputeEntity dispute = DisputeEntity.builder()
                .id(disputeId)
                .disputeReference(disputeRef)
                .transactionId(tx.id())
                .accountId(tx.accountId())
                .customerId(customerId)
                .idempotencyKey(normalizedKey)
                .merchantName(tx.merchantName())
                .transactionReference(tx.referenceNumber())
                .disputedAmount(disputedAmount)
                .currency(tx.currency())
                .reasonCode(request.reasonCode())
                .description(request.description().trim())
                .status(DisputeStatus.SUBMITTED)
                .build();

        DisputeEntity saved = disputeRepository.save(dispute);

        recordHistory(
                saved.getId(),
                null,
                DisputeStatus.SUBMITTED,
                customerId,
                customerUsername,
                "CUSTOMER",
                "Dispute submitted by customer");

        eventPublisher.publishDisputeCreated(saved);

        log.info("Created dispute {} for transaction {} (amount={} {})",
                saved.getDisputeReference(), saved.getTransactionId(),
                saved.getDisputedAmount(), saved.getCurrency());

        return disputeMapper.toResponse(saved, true);
    }

    @Transactional(readOnly = true)
    public PagedResponse<DisputeResponse> getCustomerDisputes(
            UUID customerId,
            DisputeFilterRequest filter,
            int page,
            int size) {
        Pageable pageable = buildPageable(page, size, Sort.Direction.DESC, "createdAt");
        Page<DisputeResponse> result = disputeRepository
                .findAll(DisputeSpecifications.forCustomer(customerId, filter), pageable)
                .map(d -> disputeMapper.toResponse(d, true));
        return PagedResponse.from(result);
    }

    @Transactional(readOnly = true)
    public PagedResponse<DisputeResponse> getAgentQueue(
            UUID agentId,
            DisputeFilterRequest filter,
            int page,
            int size) {
        // Oldest disputes first (FIFO) so SLA-sensitive cases appear at the top of the
        // agent queue
        Pageable pageable = buildPageable(page, size, Sort.Direction.ASC, "createdAt");
        Page<DisputeResponse> result = disputeRepository
                .findAll(DisputeSpecifications.forAgentQueue(agentId, filter), pageable)
                .map(d -> disputeMapper.toResponse(d, false));
        return PagedResponse.from(result);
    }

    @Transactional(readOnly = true)
    public DisputeDetailResponse getDisputeDetail(UUID disputeId, UUID callerId, boolean isAgent) {
        DisputeEntity dispute = isAgent
                ? disputeRepository.findById(disputeId)
                        .orElseThrow(() -> new ResourceNotFoundException("Dispute not found: " + disputeId))
                : disputeRepository.findByIdAndCustomerId(disputeId, callerId)
                        .orElseThrow(() -> new ResourceNotFoundException("Dispute not found: " + disputeId));

        List<DisputeStatusHistoryEntity> history = historyRepository.findAllByDisputeIdOrderByChangedAtAsc(disputeId);

        return disputeMapper.toDetailResponse(dispute, history, !isAgent);
    }

    @Transactional
    public DisputeDetailResponse claimDispute(UUID disputeId, UUID agentId, String agentUsername) {
        DisputeEntity dispute = disputeRepository.findById(disputeId)
                .orElseThrow(() -> new ResourceNotFoundException("Dispute not found: " + disputeId));

        if (dispute.getAssignedAgentId() != null) {
            if (dispute.getAssignedAgentId().equals(agentId)) {
                throw new InvalidDisputeOperationException("You have already claimed this dispute.");
            }
            throw new DuplicateDisputeException(
                    "This dispute has already been claimed by another agent.");
        }

        if (!dispute.getStatus().canTransitionTo(DisputeStatus.UNDER_REVIEW)) {
            throw new InvalidDisputeOperationException(
                    "Cannot claim dispute in status " + dispute.getStatus());
        }

        DisputeStatus previousStatus = dispute.getStatus();
        dispute.setAssignedAgentId(agentId);
        dispute.setAssignedAgentUsername(agentUsername);
        dispute.setStatus(DisputeStatus.UNDER_REVIEW);

        DisputeEntity saved = disputeRepository.saveAndFlush(dispute);

        String auditNote = "Claimed for investigation by " + agentUsername;
        recordHistory(
                saved.getId(),
                previousStatus,
                DisputeStatus.UNDER_REVIEW,
                agentId,
                agentUsername,
                "AGENT",
                auditNote);

        eventPublisher.publishStatusChanged(saved, previousStatus, DisputeStatus.UNDER_REVIEW, auditNote);

        List<DisputeStatusHistoryEntity> history = historyRepository.findAllByDisputeIdOrderByChangedAtAsc(disputeId);
        return disputeMapper.toDetailResponse(saved, history, false);
    }

    @Transactional
    public DisputeDetailResponse unclaimDispute(UUID disputeId, UUID agentId, String agentUsername) {
        DisputeEntity dispute = disputeRepository.findById(disputeId)
                .orElseThrow(() -> new ResourceNotFoundException("Dispute not found: " + disputeId));

        if (dispute.getAssignedAgentId() == null || !dispute.getAssignedAgentId().equals(agentId)) {
            throw new AccessDeniedException("Only the currently assigned agent can release this dispute.");
        }

        if (!dispute.getStatus().canTransitionTo(DisputeStatus.SUBMITTED)) {
            throw new InvalidDisputeOperationException(
                    "Cannot release dispute in status " + dispute.getStatus());
        }

        DisputeStatus previousStatus = dispute.getStatus();
        dispute.setAssignedAgentId(null);
        dispute.setAssignedAgentUsername(null);
        dispute.setStatus(DisputeStatus.SUBMITTED);

        DisputeEntity saved = disputeRepository.saveAndFlush(dispute);

        String auditNote = "Released back to unassigned queue by " + agentUsername;
        recordHistory(
                saved.getId(),
                previousStatus,
                DisputeStatus.SUBMITTED,
                agentId,
                agentUsername,
                "AGENT",
                auditNote);
        eventPublisher.publishStatusChanged(saved, previousStatus, DisputeStatus.SUBMITTED, auditNote);
        List history = historyRepository.findAllByDisputeIdOrderByChangedAtAsc(disputeId);
        return disputeMapper.toDetailResponse(saved, history, false);
    }

    @Transactional
    public DisputeDetailResponse updateDisputeStatus(
            UUID disputeId,
            UUID agentId,
            String agentUsername,
            UpdateDisputeStatusRequest request) {
        DisputeEntity dispute = disputeRepository.findById(disputeId)
                .orElseThrow(() -> new ResourceNotFoundException("Dispute not found: " + disputeId));
        if (dispute.getAssignedAgentId() == null || !dispute.getAssignedAgentId().equals(agentId)) {
            throw new AccessDeniedException(
                    "You must claim this dispute before updating its resolution status.");
        }
        DisputeStatus targetStatus = request.newStatus();
        if (targetStatus != DisputeStatus.APPROVED && targetStatus != DisputeStatus.REJECTED) {
            throw new InvalidDisputeOperationException(
                    "Resolution status must be APPROVED or REJECTED. Use /claim or /unclaim for assignment changes.");
        }
        if (!dispute.getStatus().canTransitionTo(targetStatus)) {
            throw new InvalidDisputeOperationException(
                    "Invalid status transition from " + dispute.getStatus() + " to " + targetStatus);
        }
        if (request.resolutionNotes() == null || request.resolutionNotes().isBlank()) {
            throw new InvalidDisputeOperationException(
                    "Resolution notes are required when approving or rejecting a dispute.");
        }
        DisputeStatus previousStatus = dispute.getStatus();
        String trimmedNotes = request.resolutionNotes().trim();
        dispute.setStatus(targetStatus);
        dispute.setResolutionNotes(trimmedNotes);
        DisputeEntity saved = disputeRepository.saveAndFlush(dispute);
        recordHistory(
                saved.getId(),
                previousStatus,
                targetStatus,
                agentId,
                agentUsername,
                "AGENT",
                trimmedNotes);
        eventPublisher.publishStatusChanged(saved, previousStatus, targetStatus, trimmedNotes);
        log.info("Dispute {} transitioned {} -> {} by agent {}",
                saved.getDisputeReference(), previousStatus, targetStatus, agentUsername);
        List history = historyRepository.findAllByDisputeIdOrderByChangedAtAsc(disputeId);
        return disputeMapper.toDetailResponse(saved, history, false);
    }

    public DisputeMetadataResponse getMetadata() {
        return new DisputeMetadataResponse(
                Arrays.stream(DisputeReasonCode.values())
                        .map(r -> new EnumOption(r.name(), r.getLabel()))
                        .toList(),
                Arrays.stream(DisputeStatus.values())
                        .map(s -> new EnumOption(s.name(), s.getLabel()))
                        .toList());
    }

    private void validateTransactionEligibility(
            TransactionDetailsResponse tx,
            UUID customerId,
            CreateDisputeRequest request) {
        if (tx == null || !customerId.equals(tx.customerId())) {
            throw new ResourceNotFoundException("Transaction not found: " + request.transactionId());
        }
        if (!"POSTED".equalsIgnoreCase(tx.status())) {
            throw new InvalidDisputeOperationException(
                    "Only POSTED transactions can be disputed. Current transaction status: " + tx.status());
        }
        Instant oldestEligibleTimestamp = Instant.now().minus(DISPUTE_WINDOW_DAYS, ChronoUnit.DAYS);
        if (tx.transactionTimestamp().isBefore(oldestEligibleTimestamp)) {
            throw new InvalidDisputeOperationException(
                    "Transactions older than " + DISPUTE_WINDOW_DAYS
                            + " days are outside the dispute eligibility window.");
        }
        if (request.disputedAmount() != null && request.disputedAmount().compareTo(tx.amount()) > 0) {
            throw new InvalidDisputeOperationException(
                    "Disputed amount (" + request.disputedAmount()
                            + ") cannot exceed the original transaction amount (" + tx.amount() + ").");
        }
    }

    private void recordHistory(
            UUID disputeId,
            DisputeStatus fromStatus,
            DisputeStatus toStatus,
            UUID actorId,
            String actorUsername,
            String actorRole,
            String notes) {
        DisputeStatusHistoryEntity entry = DisputeStatusHistoryEntity.builder()
                .id(UUID.randomUUID())
                .disputeId(disputeId)
                .fromStatus(fromStatus)
                .toStatus(toStatus)
                .changedById(actorId)
                .changedByUsername(actorUsername)
                .changedByRole(actorRole)
                .notes(notes)
                .build();
        historyRepository.save(entry);
    }

    private String generateDisputeReference() {
        long seq = disputeRepository.nextDisputeReferenceNumber();
        int currentYear = Year.now(ZoneOffset.UTC).getValue();
        return String.format(Locale.ROOT, "DSP-%d-%06d", currentYear, seq);
    }

    private Pageable buildPageable(int page, int size, Sort.Direction direction, String sortBy) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
        return PageRequest.of(safePage, safeSize, Sort.by(direction, sortBy));
    }
}