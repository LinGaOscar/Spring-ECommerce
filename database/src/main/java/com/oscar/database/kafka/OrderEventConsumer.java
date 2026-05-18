package com.oscar.database.kafka;

import com.oscar.database.dto.event.OrderPlacedEvent;
import com.oscar.database.server.TradeOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventConsumer {

    private final TradeOrderService tradeOrderService;

    /**
     * Consume order-placed events with manual ACK so we only commit
     * after successful DB write — no silent data loss on crashes.
     * concurrency=3 matches the topic's 3 partitions.
     */
    @KafkaListener(
            topics = "${trading.kafka.topics.order-placed}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleOrderPlaced(ConsumerRecord<String, OrderPlacedEvent> record, Acknowledgment ack) {
        OrderPlacedEvent event = record.value();
        log.info("Consuming order: orderNo={} partition={} offset={}",
                event.getOrderNo(), record.partition(), record.offset());

        try {
            tradeOrderService.processOrderEvent(event, record.offset(), record.partition());
            ack.acknowledge();
        } catch (Exception ex) {
            log.error("Failed to process order event: orderNo={}", event.getOrderNo(), ex);
            // Don't ACK — message will be reprocessed after consumer restart
        }
    }
}
