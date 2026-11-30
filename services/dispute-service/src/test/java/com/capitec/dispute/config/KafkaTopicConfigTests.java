package com.capitec.dispute.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KafkaTopicConfigTests {

    private final KafkaTopicConfig kafkaTopicConfig = new KafkaTopicConfig();

    @Test
    void configuresDisputeCreatedTopic() {
        NewTopic topic = kafkaTopicConfig.disputeCreatedTopic();

        assertEquals(KafkaTopicConfig.TOPIC_DISPUTE_CREATED, topic.name());
        assertEquals(3, topic.numPartitions());
        assertEquals((short) 1, topic.replicationFactor());
    }

    @Test
    void configuresDisputeStatusChangedTopic() {
        NewTopic topic = kafkaTopicConfig.disputeStatusChangedTopic();

        assertEquals(KafkaTopicConfig.TOPIC_DISPUTE_STATUS_CHANGED, topic.name());
        assertEquals(3, topic.numPartitions());
        assertEquals((short) 1, topic.replicationFactor());
    }
}
