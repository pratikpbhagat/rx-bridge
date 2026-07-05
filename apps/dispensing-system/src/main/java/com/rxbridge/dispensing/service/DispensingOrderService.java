package com.rxbridge.dispensing.service;

import com.rxbridge.dispensing.audit.AuditService;
import com.rxbridge.dispensing.domain.DispensingOrder;
import com.rxbridge.dispensing.domain.DispensingOrderStatus;
import com.rxbridge.dispensing.dto.ReceiveOrderRequest;
import com.rxbridge.dispensing.exception.NotFoundException;
import com.rxbridge.dispensing.repository.DispensingOrderRepository;
import com.rxbridge.dispensing.security.RlsSessionConfigurer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class DispensingOrderService {

    private final DispensingOrderRepository dispensingOrderRepository;
    private final RlsSessionConfigurer rlsSessionConfigurer;
    private final AuditService auditService;

    public DispensingOrderService(DispensingOrderRepository dispensingOrderRepository,
                                   RlsSessionConfigurer rlsSessionConfigurer,
                                   AuditService auditService) {
        this.dispensingOrderRepository = dispensingOrderRepository;
        this.rlsSessionConfigurer = rlsSessionConfigurer;
        this.auditService = auditService;
    }

    @Transactional
    public DispensingOrder receiveOrder(ReceiveOrderRequest request) {
        rlsSessionConfigurer.applyForCurrentActor();

        // Idempotent: patient-system may retry the internal API call safely.
        var existing = dispensingOrderRepository.findByExternalOrderReference(request.externalOrderReference());
        if (existing.isPresent()) {
            return existing.get();
        }

        DispensingOrder order = new DispensingOrder();
        order.setExternalOrderReference(request.externalOrderReference());
        order.setExternalPrescriptionReference(request.externalPrescriptionReference());
        order.setTreatmentName(request.treatmentName());
        order.setDosageInstructions(request.dosageInstructions());
        order.setShippingName(request.shippingName());
        order.setShippingAddress(request.shippingAddress());
        order.setStatus(DispensingOrderStatus.received);
        order = dispensingOrderRepository.save(order);

        auditService.log("ORDER_RECEIVED", "dispensing_order", order.getId().toString(),
                null, Map.of("status", order.getStatus().name(), "externalOrderReference", order.getExternalOrderReference()));

        return order;
    }

    @Transactional(readOnly = true)
    public DispensingOrder getOrder(UUID id) {
        rlsSessionConfigurer.applyForCurrentActor();
        return dispensingOrderRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Dispensing order not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<DispensingOrder> listOrders() {
        rlsSessionConfigurer.applyForCurrentActor();
        return dispensingOrderRepository.findAll();
    }

    @Transactional
    public DispensingOrder updateStatus(UUID id, DispensingOrderStatus newStatus) {
        rlsSessionConfigurer.applyForCurrentActor();
        DispensingOrder order = dispensingOrderRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Dispensing order not found: " + id));
        DispensingOrderStatus previous = order.getStatus();
        order.setStatus(newStatus);
        order.setUpdatedAt(Instant.now());
        order = dispensingOrderRepository.save(order);

        auditService.log("ORDER_STATUS_CHANGED", "dispensing_order", order.getId().toString(),
                Map.of("status", previous.name()), Map.of("status", newStatus.name()));

        return order;
    }
}
