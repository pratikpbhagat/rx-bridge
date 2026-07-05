package com.rxbridge.dispensing.service;

import com.rxbridge.dispensing.audit.AuditService;
import com.rxbridge.dispensing.domain.InventoryItem;
import com.rxbridge.dispensing.exception.NotFoundException;
import com.rxbridge.dispensing.repository.InventoryRepository;
import com.rxbridge.dispensing.security.RlsSessionConfigurer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final RlsSessionConfigurer rlsSessionConfigurer;
    private final AuditService auditService;

    public InventoryService(InventoryRepository inventoryRepository,
                             RlsSessionConfigurer rlsSessionConfigurer,
                             AuditService auditService) {
        this.inventoryRepository = inventoryRepository;
        this.rlsSessionConfigurer = rlsSessionConfigurer;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<InventoryItem> list() {
        rlsSessionConfigurer.applyForCurrentActor();
        return inventoryRepository.findAll();
    }

    @Transactional
    public InventoryItem updateQuantity(String sku, int quantityOnHand, int reorderThreshold) {
        rlsSessionConfigurer.applyForCurrentActor();
        InventoryItem item = inventoryRepository.findBySku(sku)
                .orElseThrow(() -> new NotFoundException("Inventory SKU not found: " + sku));

        Map<String, Object> before = Map.of(
                "quantityOnHand", item.getQuantityOnHand(), "reorderThreshold", item.getReorderThreshold());

        item.setQuantityOnHand(quantityOnHand);
        item.setReorderThreshold(reorderThreshold);
        item.setUpdatedAt(Instant.now());
        item = inventoryRepository.save(item);

        auditService.log("INVENTORY_UPDATED", "inventory", item.getId().toString(),
                before, Map.of("quantityOnHand", quantityOnHand, "reorderThreshold", reorderThreshold));

        return item;
    }
}
