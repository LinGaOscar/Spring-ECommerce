package com.oscar.database.dto.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderPlacedEvent {

    private String orderNo;
    private String idempotencyKey;
    private Long userId;
    private List<OrderItemPayload> items;
    private BigDecimal totalAmount;
    private long eventTimestamp;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderItemPayload {
        private String productPid;
        private String productTitle;
        private Integer quantity;
        private BigDecimal unitPrice;
    }
}
