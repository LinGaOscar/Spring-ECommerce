package com.oscar.database.dto.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InventoryUpdateEvent {

    private String productPid;
    private Integer delta;
    private String reason;
    private long eventTimestamp;
}
