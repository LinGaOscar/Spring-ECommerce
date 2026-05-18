package com.oscar.database.controller;

import com.oscar.database.domain.TradeOrder;
import com.oscar.database.dto.event.OrderPlacedEvent;
import com.oscar.database.model.ApiResponse;
import com.oscar.database.server.TradeOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/trade/orders")
@RequiredArgsConstructor
@Tag(name = "Trading Orders", description = "High-frequency trading order API")
public class TradeOrderController {

    private final TradeOrderService tradeOrderService;

    @PostMapping
    @Operation(summary = "Place a new order", description = "Publishes to Kafka for async processing. Idempotency-Key header prevents duplicates.")
    public ResponseEntity<ApiResponse> placeOrder(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody OrderPlacedEvent request) {
        request.setIdempotencyKey(idempotencyKey);
        TradeOrder order = tradeOrderService.placeOrder(request);
        return ResponseEntity.ok(new ApiResponse("201", "訂單建立成功", order));
    }

    @GetMapping("/{orderNo}")
    @Operation(summary = "Query order status")
    public ResponseEntity<ApiResponse> getOrder(@PathVariable String orderNo) {
        return ResponseEntity.ok(new ApiResponse("200", "正常", tradeOrderService.getByOrderNo(orderNo)));
    }
}
