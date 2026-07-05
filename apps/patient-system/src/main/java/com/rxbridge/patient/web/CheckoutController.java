package com.rxbridge.patient.web;

import com.rxbridge.patient.dto.CheckoutRequest;
import com.rxbridge.patient.dto.CheckoutResponse;
import com.rxbridge.patient.service.CheckoutService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/checkout")
public class CheckoutController {

    private final CheckoutService checkoutService;

    public CheckoutController(CheckoutService checkoutService) {
        this.checkoutService = checkoutService;
    }

    @PostMapping
    @PreAuthorize("hasRole('PATIENT')")
    public CheckoutResponse initiate(@Valid @RequestBody CheckoutRequest request, Authentication authentication) {
        UUID patientId = UUID.fromString(authentication.getName());
        return checkoutService.initiateCheckout(patientId, request.treatmentId(), request.subscribe());
    }
}
