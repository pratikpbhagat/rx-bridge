package com.rxbridge.patient.web;

import com.rxbridge.patient.dto.InternalOrderCreateRequest;
import com.rxbridge.patient.dto.OrderResponse;
import com.rxbridge.patient.service.InternalOrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Section 3.4: internal staff order creation — bypass-normal-flow tool,
 * restricted to staff roles, for phone consultations / exceptional cases.
 */
@RestController
@RequestMapping("/internal/orders")
@PreAuthorize("hasAnyRole('PRESCRIBER', 'MANAGER', 'DEVELOPER')")
public class InternalToolController {

    private final InternalOrderService internalOrderService;

    public InternalToolController(InternalOrderService internalOrderService) {
        this.internalOrderService = internalOrderService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> create(@Valid @RequestBody InternalOrderCreateRequest request,
                                                 Authentication authentication) {
        UUID staffId = UUID.fromString(authentication.getName());
        var order = internalOrderService.createOrderChain(request, staffId);
        return ResponseEntity.status(HttpStatus.CREATED).body(OrderResponse.from(order));
    }
}
