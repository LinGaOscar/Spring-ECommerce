package com.oscar.database.dto.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderProcessedEvent {

    private String orderNo;
    private Long userId;
    private String status;
    private String failureReason;
    private long eventTimestamp;
}
