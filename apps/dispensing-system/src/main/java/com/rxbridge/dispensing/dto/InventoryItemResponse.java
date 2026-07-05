package com.rxbridge.dispensing.dto;

import com.rxbridge.dispensing.domain.InventoryItem;

import java.util.UUID;

public record InventoryItemResponse(
        UUID id,
        String sku,
        String description,
        int quantityOnHand,
        int reorderThreshold
) {
    public static InventoryItemResponse from(InventoryItem item) {
        return new InventoryItemResponse(item.getId(), item.getSku(), item.getDescription(),
                item.getQuantityOnHand(), item.getReorderThreshold());
    }
}
