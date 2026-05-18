package com.oscar.database.server;

import com.oscar.database.domain.*;
import com.oscar.database.dto.event.OrderPlacedEvent;
import com.oscar.database.exception.NotFoundException;
import com.oscar.database.exception.ParameterException;
import com.oscar.database.kafka.OrderEventProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TradeOrderServiceImpl implements TradeOrderService {

    private final TradeOrderRepository tradeOrderRepository;
    private final TradeRepository tradeRepository;
    private final InventoryService inventoryService;
    private final OrderEventProducer orderEventProducer;

    /**
     * Entry point called by REST controller.
     * Persists the order as PENDING and publishes to Kafka;
     * actual inventory deduction happens in the consumer.
     */
    @Override
    @Transactional
    public TradeOrder placeOrder(OrderPlacedEvent orderRequest) {
        // Idempotency guard — duplicate submissions return the existing order
        if (tradeOrderRepository.existsByIdempotencyKey(orderRequest.getIdempotencyKey())) {
            return tradeOrderRepository.findByIdempotencyKey(orderRequest.getIdempotencyKey())
                    .orElseThrow(() -> new ParameterException("Idempotency key conflict"));
        }

        String orderNo = generateOrderNo();
        orderRequest.setOrderNo(orderNo);
        orderRequest.setEventTimestamp(Instant.now().toEpochMilli());

        TradeOrder order = new TradeOrder();
        order.setOrderNo(orderNo);
        order.setUserId(orderRequest.getUserId());
        order.setIdempotencyKey(orderRequest.getIdempotencyKey());
        order.setTotalAmount(orderRequest.getTotalAmount());
        order.setStatus(TradeOrder.OrderStatus.PENDING);

        List<TradeOrderItem> items = new ArrayList<>();
        for (OrderPlacedEvent.OrderItemPayload payload : orderRequest.getItems()) {
            TradeOrderItem item = new TradeOrderItem();
            item.setTradeOrder(order);
            item.setProductPid(payload.getProductPid());
            item.setProductTitle(payload.getProductTitle());
            item.setQuantity(payload.getQuantity());
            item.setUnitPrice(payload.getUnitPrice());
            item.setSubtotal(payload.getUnitPrice().multiply(BigDecimal.valueOf(payload.getQuantity())));
            items.add(item);
        }
        order.setItems(items);
        TradeOrder saved = tradeOrderRepository.save(order);

        // Async processing via Kafka — returns immediately to caller
        orderEventProducer.publishOrderPlaced(orderRequest);
        return saved;
    }

    /**
     * Called by the Kafka consumer. Runs inside a transaction:
     * reserves inventory for each item then records the trade execution.
     * On any failure the transaction rolls back and the message is not ACKed.
     */
    @Override
    @Transactional
    public void processOrderEvent(OrderPlacedEvent event, long kafkaOffset, int kafkaPartition) {
        TradeOrder order = tradeOrderRepository.findByOrderNo(event.getOrderNo())
                .orElseThrow(() -> new NotFoundException("Order not found: " + event.getOrderNo()));

        if (order.getStatus() != TradeOrder.OrderStatus.PENDING) {
            log.info("Order already processed, skipping: orderNo={} status={}",
                    order.getOrderNo(), order.getStatus());
            return;
        }

        order.setStatus(TradeOrder.OrderStatus.PROCESSING);
        tradeOrderRepository.save(order);

        List<Trade> trades = new ArrayList<>();
        List<String> reservedProducts = new ArrayList<>();

        try {
            for (OrderPlacedEvent.OrderItemPayload item : event.getItems()) {
                boolean reserved = inventoryService.reserveStock(item.getProductPid(), item.getQuantity());
                if (!reserved) {
                    throw new ParameterException("Insufficient stock for product: " + item.getProductPid());
                }
                reservedProducts.add(item.getProductPid());

                Trade trade = new Trade();
                trade.setOrderNo(event.getOrderNo());
                trade.setProductPid(item.getProductPid());
                trade.setUserId(event.getUserId());
                trade.setQuantity(item.getQuantity());
                trade.setExecutedPrice(item.getUnitPrice());
                trade.setTotalAmount(item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
                trade.setKafkaOffset(kafkaOffset);
                trade.setKafkaPartition(kafkaPartition);
                trades.add(trade);
            }

            for (OrderPlacedEvent.OrderItemPayload item : event.getItems()) {
                inventoryService.confirmDeduction(item.getProductPid(), item.getQuantity());
            }

            tradeRepository.saveAll(trades);
            order.setStatus(TradeOrder.OrderStatus.COMPLETED);
            tradeOrderRepository.save(order);

            log.info("Order completed: orderNo={}", event.getOrderNo());

        } catch (Exception ex) {
            log.error("Order processing failed: orderNo={} reason={}", event.getOrderNo(), ex.getMessage());
            // Release any reservations already taken before the failure
            for (String pid : reservedProducts) {
                event.getItems().stream()
                        .filter(i -> i.getProductPid().equals(pid))
                        .findFirst()
                        .ifPresent(i -> inventoryService.releaseReservation(pid, i.getQuantity()));
            }
            order.setStatus(TradeOrder.OrderStatus.FAILED);
            tradeOrderRepository.save(order);
            throw ex;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public TradeOrder getByOrderNo(String orderNo) {
        return tradeOrderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new NotFoundException("Order not found: " + orderNo));
    }

    private String generateOrderNo() {
        return "ORD" + System.currentTimeMillis() + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }
}
