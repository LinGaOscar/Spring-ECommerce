package com.oscar.database.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Value("${trading.kafka.topics.order-placed}")
    private String orderPlacedTopic;

    @Value("${trading.kafka.topics.order-processed}")
    private String orderProcessedTopic;

    @Value("${trading.kafka.topics.inventory-update}")
    private String inventoryUpdateTopic;

    @Value("${trading.kafka.partition-count:3}")
    private int partitionCount;

    @Value("${trading.kafka.replication-factor:1}")
    private short replicationFactor;

    @Bean
    public NewTopic orderPlacedTopic() {
        return TopicBuilder.name(orderPlacedTopic)
                .partitions(partitionCount)
                .replicas(replicationFactor)
                .build();
    }

    @Bean
    public NewTopic orderProcessedTopic() {
        return TopicBuilder.name(orderProcessedTopic)
                .partitions(partitionCount)
                .replicas(replicationFactor)
                .build();
    }

    @Bean
    public NewTopic inventoryUpdateTopic() {
        return TopicBuilder.name(inventoryUpdateTopic)
                .partitions(partitionCount)
                .replicas(replicationFactor)
                .build();
    }
}
