package com.rxbridge.patient.web;

import com.rxbridge.patient.dto.*;
import com.rxbridge.patient.service.SubscriptionService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    public SubscriptionController(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @GetMapping("/account/subscriptions")
    @PreAuthorize("hasRole('PATIENT')")
    public List<SubscriptionResponse> mySubscriptions(Authentication authentication) {
        UUID patientId = UUID.fromString(authentication.getName());
        return subscriptionService.forPatient(patientId).stream().map(SubscriptionResponse::from).toList();
    }

    @PostMapping("/account/subscriptions/{subscriptionId}/adjustment-requests")
    @PreAuthorize("hasRole('PATIENT')")
    public AdjustmentRequestResponse requestAdjustment(@PathVariable UUID subscriptionId,
                                                        @Valid @RequestBody CreateAdjustmentRequest request,
                                                        Authentication authentication) {
        UUID patientId = UUID.fromString(authentication.getName());
        return AdjustmentRequestResponse.from(
                subscriptionService.requestAdjustment(subscriptionId, patientId, null, request.requestedChange()));
    }

    @GetMapping("/prescriber/subscription-adjustments")
    @PreAuthorize("hasAnyRole('PRESCRIBER', 'MANAGER', 'DEVELOPER')")
    public List<AdjustmentRequestResponse> pendingAdjustmentRequests() {
        return subscriptionService.pendingAdjustmentRequests().stream().map(AdjustmentRequestResponse::from).toList();
    }

    @GetMapping("/prescriber/subscriptions")
    @PreAuthorize("hasAnyRole('PRESCRIBER', 'MANAGER', 'DEVELOPER')")
    public List<SubscriptionResponse> allSubscriptions() {
        return subscriptionService.listAll().stream().map(SubscriptionResponse::from).toList();
    }

    @PostMapping("/prescriber/subscription-adjustments/{requestId}/review")
    @PreAuthorize("hasAnyRole('PRESCRIBER', 'MANAGER', 'DEVELOPER')")
    public AdjustmentRequestResponse review(@PathVariable UUID requestId,
                                             @RequestBody ReviewAdjustmentRequest request,
                                             Authentication authentication) {
        UUID reviewerId = UUID.fromString(authentication.getName());
        return AdjustmentRequestResponse.from(
                subscriptionService.reviewAdjustmentRequest(requestId, reviewerId, request.approve()));
    }

    /**
     * Test/demo-only: manually triggers the same effect as a Stripe
     * invoice.payment_succeeded webhook for a recurring subscription cycle.
     * Real Stripe fires this automatically on each billing interval; under
     * mock payments (no Stripe account configured) nothing ever will, so
     * this lets Section 3.3's recurring-cycle behavior be exercised anyway.
     */
    @PostMapping("/prescriber/subscriptions/{subscriptionId}/simulate-next-cycle")
    @PreAuthorize("hasAnyRole('PRESCRIBER', 'MANAGER', 'DEVELOPER')")
    public PrescriptionResponse simulateNextCycle(@PathVariable UUID subscriptionId) {
        return PrescriptionResponse.from(subscriptionService.simulateNextCycle(subscriptionId));
    }
}
