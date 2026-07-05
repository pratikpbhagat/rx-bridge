package com.rxbridge.dispensing.web;

import com.rxbridge.dispensing.dto.InventoryItemResponse;
import com.rxbridge.dispensing.dto.UpdateInventoryRequest;
import com.rxbridge.dispensing.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('DISPENSER', 'MANAGER', 'DEVELOPER')")
    public List<InventoryItemResponse> list() {
        return inventoryService.list().stream().map(InventoryItemResponse::from).toList();
    }

    @PatchMapping("/{sku}")
    @PreAuthorize("hasAnyRole('MANAGER', 'DEVELOPER')")
    public InventoryItemResponse update(@PathVariable String sku, @Valid @RequestBody UpdateInventoryRequest request) {
        return InventoryItemResponse.from(
                inventoryService.updateQuantity(sku, request.quantityOnHand(), request.reorderThreshold()));
    }
}
