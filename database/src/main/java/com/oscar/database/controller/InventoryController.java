package com.oscar.database.controller;

import com.oscar.database.domain.Inventory;
import com.oscar.database.model.ApiResponse;
import com.oscar.database.server.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/trade/inventory")
@RequiredArgsConstructor
@Tag(name = "Inventory", description = "Product inventory management")
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping("/{productPid}")
    @Operation(summary = "Get inventory by product PID")
    public ApiResponse<Inventory> getInventory(@PathVariable String productPid) {
        return ApiResponse.success(inventoryService.getByProductPid(productPid));
    }

    @PutMapping("/{productPid}")
    @Operation(summary = "Set inventory quantity for a product")
    public ApiResponse<Inventory> setInventory(
            @PathVariable String productPid,
            @RequestParam int quantity) {
        return ApiResponse.success(inventoryService.createOrUpdate(productPid, quantity));
    }
}
