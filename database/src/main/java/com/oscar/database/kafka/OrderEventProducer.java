package com.oscar.database.kafka;

import com.oscar.database.dto.event.OrderPlacedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;
import org.springframework.util.concurrent.ListenableFutureCallback;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${trading.kafka.topics.order-placed}")
    private String orderPlacedTopic;

    public void publishOrderPlaced(OrderPlacedEvent event) {
        // Partition by userId so orders from the same user are processed in order
        String partitionKey = String.valueOf(event.getUserId());

        kafkaTemplate.send(orderPlacedTopic, partitionKey, event)
                .addCallback(new ListenableFutureCallback<>() {
                    @Override
                    public void onSuccess(SendResult<String, Object> result) {
                        log.info("Order published: orderNo={} partition={} offset={}",
                                event.getOrderNo(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    }

                    @Override
                    public void onFailure(Throwable ex) {
                        log.error("Failed to publish order: orderNo={}", event.getOrderNo(), ex);
                    }
                });
    }
}
