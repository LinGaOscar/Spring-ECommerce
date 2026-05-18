package com.oscar.database.server;

import com.oscar.database.domain.TradeOrder;
import com.oscar.database.dto.event.OrderPlacedEvent;

public interface TradeOrderService {

    TradeOrder placeOrder(OrderPlacedEvent orderRequest);

    void processOrderEvent(OrderPlacedEvent event, long kafkaOffset, int kafkaPartition);

    TradeOrder getByOrderNo(String orderNo);
}
