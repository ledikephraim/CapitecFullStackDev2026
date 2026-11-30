package com.capitec.dispute.event;

import com.capitec.dispute.config.KafkaTopicConfig;
import com.capitec.dispute.model.DisputeEntity;
import com.capitec.dispute.model.DisputeReasonCode;
import com.capitec.dispute.model.DisputeStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DisputeEventPublisherTests {

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, Object> kafkaTemplate = mock(KafkaTemplate.class);

    private DisputeEventPublisher eventPublisher;

    @BeforeEach
    void setUp() {
        eventPublisher = new DisputeEventPublisher(kafkaTemplate);
    }

    @Test
    void publishesDisputeCreatedEventWithDisputeIdAsKey() {
        DisputeEntity dispute = dispute();
        when(kafkaTemplate.send(
                eq(KafkaTopicConfig.TOPIC_DISPUTE_CREATED),
                eq(dispute.getId().toString()),
                any(Object.class)))
                .thenReturn(new CompletableFuture<SendResult<String, Object>>());

        eventPublisher.publishDisputeCreated(dispute);

        ArgumentCaptor<Object> payloadCaptor = ArgumentCaptor.forClass(Object.class);
        verify(kafkaTemplate).send(
                eq(KafkaTopicConfig.TOPIC_DISPUTE_CREATED),
                eq(dispute.getId().toString()),
                payloadCaptor.capture());
        DisputeCreatedEvent event = assertInstanceOf(DisputeCreatedEvent.class, payloadCaptor.getValue());
        assertNotNull(event.eventId());
        assertEquals(dispute.getId(), event.disputeId());
        assertEquals(dispute.getDisputeReference(), event.disputeReference());
        assertEquals(dispute.getTransactionId(), event.transactionId());
        assertEquals(dispute.getAccountId(), event.accountId());
        assertEquals(dispute.getCustomerId(), event.customerId());
        assertEquals(dispute.getReasonCode().name(), event.reasonCode());
        assertNotNull(event.occurredAt());
    }

    @Test
    void publishesStatusChangeWithNullFromStatusWhenDisputeIsNew() {
        DisputeEntity dispute = dispute();
        when(kafkaTemplate.send(
                eq(KafkaTopicConfig.TOPIC_DISPUTE_STATUS_CHANGED),
                eq(dispute.getId().toString()),
                any(Object.class)))
                .thenReturn(new CompletableFuture<SendResult<String, Object>>());

        eventPublisher.publishStatusChanged(dispute, null, DisputeStatus.SUBMITTED, "Created");

        ArgumentCaptor<Object> payloadCaptor = ArgumentCaptor.forClass(Object.class);
        verify(kafkaTemplate).send(
                eq(KafkaTopicConfig.TOPIC_DISPUTE_STATUS_CHANGED),
                eq(dispute.getId().toString()),
                payloadCaptor.capture());
        DisputeStatusChangedEvent event = assertInstanceOf(DisputeStatusChangedEvent.class, payloadCaptor.getValue());
        assertEquals(dispute.getId(), event.disputeId());
        assertNull(event.fromStatus());
        assertEquals(DisputeStatus.SUBMITTED.name(), event.toStatus());
        assertEquals("Created", event.resolutionNotes());
        assertNotNull(event.occurredAt());
    }

    @Test
    void doesNotPropagateSynchronousKafkaSendFailure() {
        DisputeEntity dispute = dispute();
        when(kafkaTemplate.send(
                eq(KafkaTopicConfig.TOPIC_DISPUTE_CREATED),
                eq(dispute.getId().toString()),
                any(Object.class)))
                .thenThrow(new IllegalStateException("broker unavailable"));

        assertDoesNotThrow(() -> eventPublisher.publishDisputeCreated(dispute));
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
                .build();
    }
}
