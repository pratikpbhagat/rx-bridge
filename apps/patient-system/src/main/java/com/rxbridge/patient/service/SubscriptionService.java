package com.rxbridge.patient.service;

import com.rxbridge.patient.audit.AuditService;
import com.rxbridge.patient.domain.Order;
import com.rxbridge.patient.domain.Prescription;
import com.rxbridge.patient.domain.Subscription;
import com.rxbridge.patient.domain.SubscriptionAdjustmentRequest;
import com.rxbridge.patient.domain.Treatment;
import com.rxbridge.patient.exception.NotFoundException;
import com.rxbridge.patient.repository.OrderRepository;
import com.rxbridge.patient.repository.SubscriptionAdjustmentRequestRepository;
import com.rxbridge.patient.repository.SubscriptionRepository;
import com.rxbridge.patient.repository.TreatmentRepository;
import com.rxbridge.patient.security.RlsSessionConfigurer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Implements Section 3.3, the most distinctive requirement in the brief:
 * `current_dosage_instructions` is never edited directly — only through
 * subscription_adjustment_requests — and each billing cycle generates a
 * fresh prescriptions row referencing the dosage in force at generation
 * time, so a mid-cycle dosage change never rewrites history.
 */
@Service
public class SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionAdjustmentRequestRepository adjustmentRequestRepository;
    private final TreatmentRepository treatmentRepository;
    private final OrderRepository orderRepository;
    private final PrescriptionService prescriptionService;
    private final RlsSessionConfigurer rlsSessionConfigurer;
    private final AuditService auditService;

    public SubscriptionService(SubscriptionRepository subscriptionRepository,
                                SubscriptionAdjustmentRequestRepository adjustmentRequestRepository,
                                TreatmentRepository treatmentRepository,
                                OrderRepository orderRepository,
                                PrescriptionService prescriptionService,
                                RlsSessionConfigurer rlsSessionConfigurer,
                                AuditService auditService) {
        this.subscriptionRepository = subscriptionRepository;
        this.adjustmentRequestRepository = adjustmentRequestRepository;
        this.treatmentRepository = treatmentRepository;
        this.orderRepository = orderRepository;
        this.prescriptionService = prescriptionService;
        this.rlsSessionConfigurer = rlsSessionConfigurer;
        this.auditService = auditService;
    }

    @Transactional
    public Subscription createFromCheckout(UUID patientId, UUID treatmentId, UUID originatingConsultationId,
                                            String initialDosageInstructions, String stripeSubscriptionId) {
        rlsSessionConfigurer.applyForCurrentActor();
        Treatment treatment = treatmentRepository.findById(treatmentId)
                .orElseThrow(() -> new NotFoundException("Treatment not found: " + treatmentId));

        Subscription subscription = new Subscription();
        subscription.setPatientId(patientId);
        subscription.setTreatmentId(treatmentId);
        subscription.setOriginatingConsultationId(originatingConsultationId);
        subscription.setBillingIntervalDays(treatment.getBillingIntervalDays());
        subscription.setCurrentDosageInstructions(initialDosageInstructions);
        subscription.setNextIssueDate(LocalDate.now().plusDays(treatment.getBillingIntervalDays()));
        subscription.setStripeSubscriptionId(stripeSubscriptionId);
        subscription = subscriptionRepository.save(subscription);

        auditService.log("SUBSCRIPTION_CREATED", "subscription", subscription.getId().toString(), null,
                Map.of("treatmentId", treatmentId.toString()));

        return subscription;
    }

    @Transactional(readOnly = true)
    public List<Subscription> forPatient(UUID patientId) {
        rlsSessionConfigurer.applyForCurrentActor();
        return subscriptionRepository.findByPatientIdOrderByCreatedAtDesc(patientId);
    }

    @Transactional(readOnly = true)
    public List<Subscription> listAll() {
        rlsSessionConfigurer.applyForCurrentActor();
        return subscriptionRepository.findAll();
    }

    @Transactional
    public SubscriptionAdjustmentRequest requestAdjustment(UUID subscriptionId, UUID patientId, UUID staffId, String requestedChange) {
        rlsSessionConfigurer.applyForCurrentActor();
        subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new NotFoundException("Subscription not found: " + subscriptionId));

        SubscriptionAdjustmentRequest request = new SubscriptionAdjustmentRequest();
        request.setSubscriptionId(subscriptionId);
        request.setRequestedByPatientId(patientId);
        request.setRequestedByStaffId(staffId);
        request.setRequestedChange(requestedChange);
        request = adjustmentRequestRepository.save(request);

        auditService.log("ADJUSTMENT_REQUESTED", "subscription_adjustment_request", request.getId().toString(), null,
                Map.of("subscriptionId", subscriptionId.toString(), "requestedChange", requestedChange));

        return request;
    }

    @Transactional(readOnly = true)
    public List<SubscriptionAdjustmentRequest> pendingAdjustmentRequests() {
        rlsSessionConfigurer.applyForCurrentActor();
        return adjustmentRequestRepository.findByStatusOrderByCreatedAtAsc(SubscriptionAdjustmentRequest.Status.pending);
    }

    @Transactional
    public SubscriptionAdjustmentRequest reviewAdjustmentRequest(UUID requestId, UUID reviewerId, boolean approve) {
        rlsSessionConfigurer.applyForCurrentActor();
        SubscriptionAdjustmentRequest request = adjustmentRequestRepository.findById(requestId)
                .orElseThrow(() -> new NotFoundException("Adjustment request not found: " + requestId));

        if (request.getStatus() != SubscriptionAdjustmentRequest.Status.pending) {
            throw new IllegalStateException("Only pending adjustment requests can be reviewed");
        }

        request.setStatus(approve ? SubscriptionAdjustmentRequest.Status.approved : SubscriptionAdjustmentRequest.Status.rejected);
        request.setReviewedBy(reviewerId);
        request.setReviewedAt(java.time.Instant.now());
        adjustmentRequestRepository.save(request);

        if (approve) {
            Subscription subscription = subscriptionRepository.findById(request.getSubscriptionId())
                    .orElseThrow(() -> new NotFoundException("Subscription not found: " + request.getSubscriptionId()));
            String before = subscription.getCurrentDosageInstructions();
            subscription.setCurrentDosageInstructions(request.getRequestedChange());
            subscriptionRepository.save(subscription);

            auditService.log("SUBSCRIPTION_DOSAGE_ADJUSTED", "subscription", subscription.getId().toString(),
                    Map.of("currentDosageInstructions", before),
                    Map.of("currentDosageInstructions", request.getRequestedChange()));
        }

        auditService.log("ADJUSTMENT_REQUEST_REVIEWED", "subscription_adjustment_request", request.getId().toString(),
                Map.of("status", "pending"), Map.of("status", request.getStatus().name()));

        return request;
    }

    /**
     * Test/demo convenience: manually fires the same code path as a Stripe
     * invoice.payment_succeeded webhook, for subscriptions created under
     * mock payments (no real Stripe account, so no real webhook will ever
     * arrive). Looks the subscription up by its own id since callers won't
     * have a real Stripe subscription id to hand.
     */
    @Transactional
    public Prescription simulateNextCycle(UUID subscriptionId) {
        rlsSessionConfigurer.applyForCurrentActor();
        Subscription subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new NotFoundException("Subscription not found: " + subscriptionId));
        return generateNextCycle(subscription.getStripeSubscriptionId());
    }

    /**
     * Called on each Stripe invoice.payment_succeeded webhook for a
     * recurring subscription: generates a fresh prescriptions row
     * referencing the subscription's *current* dosage, and either
     * auto-approves within the treatment's configured policy or leaves it
     * pending_review for a fresh prescriber checkpoint.
     */
    @Transactional
    public Prescription generateNextCycle(String stripeSubscriptionId) {
        // No HTTP-authenticated actor exists for a Stripe-webhook-triggered
        // write — run the whole operation (including nested service calls
        // that each re-apply the RLS session context) as the SYSTEM role.
        return rlsSessionConfigurer.runAsSystem(() -> {
            rlsSessionConfigurer.applyForCurrentActor();

            Subscription subscription = subscriptionRepository.findAll().stream()
                    .filter(s -> stripeSubscriptionId.equals(s.getStripeSubscriptionId()))
                    .findFirst()
                    .orElseThrow(() -> new NotFoundException("No local subscription for Stripe subscription: " + stripeSubscriptionId));

            Treatment treatment = treatmentRepository.findById(subscription.getTreatmentId())
                    .orElseThrow(() -> new NotFoundException("Treatment not found: " + subscription.getTreatmentId()));

            Prescription prescription = prescriptionService.create(
                    subscription.getPatientId(), subscription.getOriginatingConsultationId(), subscription.getTreatmentId(),
                    subscription.getCurrentDosageInstructions(), Prescription.CreatedVia.recurring_billing, null,
                    subscription.getId());

            // One order per issue, per the doc's one-to-one prescriptions<->orders
            // rule — payment for this cycle was already captured by Stripe's
            // subscription invoice, so it's recorded paid immediately.
            Order order = new Order();
            order.setPrescriptionId(prescription.getId());
            order.setPatientId(subscription.getPatientId());
            order.setTotalAmount(treatment.getBasePrice());
            order.setStatus(Order.Status.paid);
            orderRepository.save(order);

            if (treatment.isAutoApproveRecurring()) {
                prescription = prescriptionService.approve(prescription.getId(), null);
            }

            subscription.setNextIssueDate(subscription.getNextIssueDate().plusDays(subscription.getBillingIntervalDays()));
            subscriptionRepository.save(subscription);

            auditService.log("SUBSCRIPTION_CYCLE_GENERATED", "prescription", prescription.getId().toString(), null,
                    Map.of("subscriptionId", subscription.getId().toString(), "autoApproved", treatment.isAutoApproveRecurring()));

            return prescription;
        });
    }
}
