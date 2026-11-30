package com.capitec.transaction.event;

import com.capitec.transaction.model.AccountEntity;
import com.capitec.transaction.model.ProcessedEventEntity;
import com.capitec.transaction.model.TransactionEntity;
import com.capitec.transaction.model.TransactionStatus;
import com.capitec.transaction.repo.AccountRepository;
import com.capitec.transaction.repo.ProcessedEventRepository;
import com.capitec.transaction.repo.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class DisputeApprovedConsumer {

    public record DisputeStatusChangedEvent(
            UUID eventId,
            UUID disputeId,
            String disputeReference,
            UUID transactionId,
            UUID accountId,
            UUID customerId,
            String merchantName,
            BigDecimal disputedAmount,
            String currency,
            String fromStatus,
            String toStatus,
            String resolutionNotes,
            Instant occurredAt
    ) {}

    private final ProcessedEventRepository processedEventRepository;
    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;

    @Transactional
    @KafkaListener(
            topics = "dispute.status.changed",
            groupId = "transaction-service-group"
    )
    public void onDisputeStatusChanged(DisputeStatusChangedEvent event) {
        if (event == null || !"APPROVED".equalsIgnoreCase(event.toStatus())) {
            return;
        }

        if (processedEventRepository.existsById(event.eventId())) {
            log.info("Skipping already processed event {} for dispute {}",
                    event.eventId(), event.disputeReference());
            return;
        }

        TransactionEntity transaction = transactionRepository.findById(event.transactionId())
                .orElseThrow(() -> new IllegalStateException(
                        "Transaction not found for approved dispute: " + event.transactionId()));

        if (transaction.getStatus() == TransactionStatus.POSTED) {
            transaction.setStatus(TransactionStatus.REVERSED);
            transactionRepository.save(transaction);

            AccountEntity account = accountRepository.findById(event.accountId())
                    .orElseThrow(() -> new IllegalStateException(
                            "Account not found for refund: " + event.accountId()));

            account.setCurrentBalance(account.getCurrentBalance().add(event.disputedAmount()));
            accountRepository.save(account);
        }

        processedEventRepository.save(new ProcessedEventEntity(
                event.eventId(), "DisputeApproved", Instant.now()));

        log.info("Reversed transaction {} and refunded {} {} for approved dispute {}",
                event.transactionId(), event.disputedAmount(), event.currency(), event.disputeReference());
    }
}
