package com.rxbridge.dispensing.web;

import com.rxbridge.dispensing.dto.DispatchResponse;
import com.rxbridge.dispensing.dto.DispensingOrderResponse;
import com.rxbridge.dispensing.dto.LabelResponse;
import com.rxbridge.dispensing.dto.ReceiveOrderRequest;
import com.rxbridge.dispensing.service.DispatchService;
import com.rxbridge.dispensing.service.DispensingOrderService;
import com.rxbridge.dispensing.service.LabelService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Versioned internal API contract consumed by the Patient/Prescribing System.
 */
@RestController
@RequestMapping("/api/v1/orders")
public class DispensingOrderController {

    private final DispensingOrderService dispensingOrderService;
    private final LabelService labelService;
    private final DispatchService dispatchService;

    public DispensingOrderController(DispensingOrderService dispensingOrderService,
                                      LabelService labelService,
                                      DispatchService dispatchService) {
        this.dispensingOrderService = dispensingOrderService;
        this.labelService = labelService;
        this.dispatchService = dispatchService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SERVICE', 'MANAGER', 'DEVELOPER')")
    public ResponseEntity<DispensingOrderResponse> receiveOrder(@Valid @RequestBody ReceiveOrderRequest request) {
        var order = dispensingOrderService.receiveOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(DispensingOrderResponse.from(order));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('DISPENSER', 'MANAGER', 'DEVELOPER', 'SERVICE')")
    public List<DispensingOrderResponse> listOrders() {
        return dispensingOrderService.listOrders().stream().map(DispensingOrderResponse::from).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('DISPENSER', 'MANAGER', 'DEVELOPER', 'SERVICE')")
    public DispensingOrderResponse getOrder(@PathVariable UUID id) {
        return DispensingOrderResponse.from(dispensingOrderService.getOrder(id));
    }

    @PostMapping("/{id}/labels")
    @PreAuthorize("hasAnyRole('DISPENSER', 'MANAGER', 'DEVELOPER')")
    public ResponseEntity<LabelResponse> generateLabel(@PathVariable UUID id) {
        var label = labelService.generateLabel(id);
        return ResponseEntity.status(HttpStatus.CREATED).body(LabelResponse.from(label));
    }

    @GetMapping("/{id}/labels")
    @PreAuthorize("hasAnyRole('DISPENSER', 'MANAGER', 'DEVELOPER')")
    public List<LabelResponse> listLabels(@PathVariable UUID id) {
        return labelService.listForOrder(id).stream().map(LabelResponse::from).toList();
    }

    @PostMapping("/{id}/dispatch")
    @PreAuthorize("hasAnyRole('DISPENSER', 'MANAGER', 'DEVELOPER')")
    public ResponseEntity<DispatchResponse> dispatchOrder(@PathVariable UUID id) {
        var dispatch = dispatchService.dispatchOrder(id);
        return ResponseEntity.status(HttpStatus.CREATED).body(DispatchResponse.from(dispatch));
    }

    @GetMapping("/{id}/dispatch")
    @PreAuthorize("hasAnyRole('DISPENSER', 'MANAGER', 'DEVELOPER')")
    public List<DispatchResponse> listDispatches(@PathVariable UUID id) {
        return dispatchService.listForOrder(id).stream().map(DispatchResponse::from).toList();
    }
}
