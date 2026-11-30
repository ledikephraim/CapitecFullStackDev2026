package com.capitec.dispute.event;

import com.capitec.dispute.config.KafkaTopicConfig;
import com.capitec.dispute.model.DisputeEntity;
import com.capitec.dispute.model.DisputeStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class DisputeEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishDisputeCreated(DisputeEntity dispute) {
        DisputeCreatedEvent event = new DisputeCreatedEvent(
                UUID.randomUUID(),
                dispute.getId(),
                dispute.getDisputeReference(),
                dispute.getTransactionId(),
                dispute.getAccountId(),
                dispute.getCustomerId(),
                dispute.getMerchantName(),
                dispute.getDisputedAmount(),
                dispute.getCurrency(),
                dispute.getReasonCode().name(),
                Instant.now()
        );

        sendEvent(KafkaTopicConfig.TOPIC_DISPUTE_CREATED, dispute.getId().toString(), event);
    }

    public void publishStatusChanged(
            DisputeEntity dispute,
            DisputeStatus fromStatus,
            DisputeStatus toStatus,
            String notes) {
        DisputeStatusChangedEvent event = new DisputeStatusChangedEvent(
                UUID.randomUUID(),
                dispute.getId(),
                dispute.getDisputeReference(),
                dispute.getTransactionId(),
                dispute.getAccountId(),
                dispute.getCustomerId(),
                dispute.getMerchantName(),
                dispute.getDisputedAmount(),
                dispute.getCurrency(),
                fromStatus != null ? fromStatus.name() : null,
                toStatus.name(),
                notes,
                Instant.now()
        );

        sendEvent(KafkaTopicConfig.TOPIC_DISPUTE_STATUS_CHANGED, dispute.getId().toString(), event);
    }

    private void sendEvent(String topic, String partitionKey, Object payload) {
        try {
            kafkaTemplate.send(topic, partitionKey, payload)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish event to topic {} for key {}: {}",
                                    topic, partitionKey, ex.getMessage(), ex);
                        } else {
                            log.info("Published {} to topic {} [partition={}, offset={}]",
                                    payload.getClass().getSimpleName(),
                                    topic,
                                    result.getRecordMetadata().partition(),
                                    result.getRecordMetadata().offset());
                        }
                    });
        } catch (Exception ex) {
            // Do not roll back the committed dispute DB transaction if Kafka is temporarily unreachable
            log.error("Kafka producer error while sending to topic {} for key {}: {}",
                    topic, partitionKey, ex.getMessage(), ex);
        }
    }
}
