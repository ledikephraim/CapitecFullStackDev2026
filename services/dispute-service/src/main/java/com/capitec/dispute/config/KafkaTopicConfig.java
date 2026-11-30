package com.capitec.dispute.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    public static final String TOPIC_DISPUTE_CREATED = "dispute.created";
    public static final String TOPIC_DISPUTE_STATUS_CHANGED = "dispute.status.changed";

    @Bean
    public NewTopic disputeCreatedTopic() {
        return TopicBuilder.name(TOPIC_DISPUTE_CREATED)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic disputeStatusChangedTopic() {
        return TopicBuilder.name(TOPIC_DISPUTE_STATUS_CHANGED)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
