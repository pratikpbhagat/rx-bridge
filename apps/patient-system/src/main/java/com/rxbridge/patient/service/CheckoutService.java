package com.rxbridge.patient.service;

import com.rxbridge.patient.audit.AuditService;
import com.rxbridge.patient.billing.StripeService;
import com.rxbridge.patient.domain.Consultation;
import com.rxbridge.patient.domain.Order;
import com.rxbridge.patient.domain.Prescription;
import com.rxbridge.patient.domain.Treatment;
import com.rxbridge.patient.dto.CheckoutResponse;
import com.rxbridge.patient.exception.ForbiddenException;
import com.rxbridge.patient.exception.NotFoundException;
import com.rxbridge.patient.repository.ConsultationRepository;
import com.rxbridge.patient.repository.OrderRepository;
import com.rxbridge.patient.repository.TreatmentRepository;
import com.rxbridge.patient.security.RlsSessionConfigurer;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

/**
 * Implements Section 3.1 step 6: checkout requires a `consultations` row
 * with outcome=proceed for that patient+treatment (enforced server-side,
 * never trusting a client-side gate alone), and payment capture never
 * bypasses the pending_review prescription checkpoint.
 */
@Service
public class CheckoutService {

    private final ConsultationRepository consultationRepository;
    private final TreatmentRepository treatmentRepository;
    private final OrderRepository orderRepository;
    private final PrescriptionService prescriptionService;
    private final SubscriptionService subscriptionService;
    private final StripeService stripeService;
    private final RlsSessionConfigurer rlsSessionConfigurer;
    private final AuditService auditService;
    private final String stripeSecretKey;
    private final String webBaseUrl;

    public CheckoutService(ConsultationRepository consultationRepository,
                            TreatmentRepository treatmentRepository,
                            OrderRepository orderRepository,
                            PrescriptionService prescriptionService,
                            SubscriptionService subscriptionService,
                            StripeService stripeService,
                            RlsSessionConfigurer rlsSessionConfigurer,
                            AuditService auditService,
                            @Value("${stripe.secret-key}") String stripeSecretKey,
                            @Value("${rxbridge.web-base-url:http://localhost:3000}") String webBaseUrl) {
        this.consultationRepository = consultationRepository;
        this.treatmentRepository = treatmentRepository;
        this.orderRepository = orderRepository;
        this.prescriptionService = prescriptionService;
        this.subscriptionService = subscriptionService;
        this.stripeService = stripeService;
        this.rlsSessionConfigurer = rlsSessionConfigurer;
        this.auditService = auditService;
        this.stripeSecretKey = stripeSecretKey;
        this.webBaseUrl = webBaseUrl;
    }

    /**
     * True when no real Stripe test/live key has been configured. Checked
     * by length/shape rather than matching one exact placeholder string
     * (application.yml's default, .env.example's "sk_test_replace_me",
     * etc. all look different) — real Stripe secret keys are always long
     * (100+ chars), so anything short is unmistakably not one. Lets the
     * whole app run and be demoed/tested end-to-end (including
     * subscriptions) without a Stripe account, the same spirit as
     * MockCourierProvider and MockIdentityVerificationProvider elsewhere.
     */
    private boolean mockPaymentsEnabled() {
        return stripeSecretKey == null || stripeSecretKey.isBlank()
                || !stripeSecretKey.matches("^sk_(test|live)_[A-Za-z0-9]{40,}$");
    }

    @Transactional
    public CheckoutResponse initiateCheckout(UUID patientId, UUID treatmentId, boolean subscribe) {
        rlsSessionConfigurer.applyForCurrentActor();

        Consultation consultation = consultationRepository
                .findFirstByPatientIdAndTreatmentIdAndOutcomeOrderBySubmittedAtDesc(
                        patientId, treatmentId, Consultation.Outcome.proceed)
                .orElseThrow(() -> new ForbiddenException(
                        "A completed consultation with outcome=proceed is required before checkout for this treatment"));

        Treatment treatment = treatmentRepository.findById(treatmentId)
                .orElseThrow(() -> new NotFoundException("Treatment not found: " + treatmentId));

        boolean asSubscription = subscribe && treatment.isSubscriptionEligible();

        Prescription prescription = prescriptionService.create(
                patientId, consultation.getId(), treatmentId,
                defaultDosageInstructions(treatment), Prescription.CreatedVia.patient_web, null, null);

        Order order = new Order();
        order.setPrescriptionId(prescription.getId());
        order.setPatientId(patientId);
        order.setTotalAmount(treatment.getBasePrice());
        order = orderRepository.save(order);

        if (mockPaymentsEnabled()) {
            return completeMockCheckout(order, prescription, treatment, patientId, consultation, asSubscription);
        }

        try {
            Session session = asSubscription
                    ? stripeService.createSubscriptionCheckoutSession(order, treatment)
                    : stripeService.createOneOffCheckoutSession(order, treatment);

            order.setStripeCheckoutSessionId(session.getId());
            orderRepository.save(order);

            auditService.log("CHECKOUT_INITIATED", "order", order.getId().toString(), null,
                    Map.of("prescriptionId", prescription.getId().toString(), "subscription", asSubscription));

            return new CheckoutResponse(order.getId(), session.getUrl());
        } catch (StripeException e) {
            throw new IllegalStateException("Failed to create Stripe checkout session: " + e.getMessage(), e);
        }
    }

    /**
     * No Stripe account configured: simulate an instantly-successful
     * payment (what checkout.session.completed + the initial
     * invoice.payment_succeeded would otherwise do), so the rest of the
     * pipeline — prescriber review, dispensing sync, recurring cycles via
     * SubscriptionService.generateNextCycle — is fully testable without one.
     */
    private CheckoutResponse completeMockCheckout(Order order, Prescription prescription, Treatment treatment,
                                                   UUID patientId, Consultation consultation, boolean asSubscription) {
        order.setStatus(Order.Status.paid);
        order.setStripeCheckoutSessionId("mock_cs_" + UUID.randomUUID());
        order.setStripePaymentIntentId("mock_pi_" + UUID.randomUUID());
        orderRepository.save(order);

        if (asSubscription) {
            var subscription = subscriptionService.createFromCheckout(
                    patientId, treatment.getId(), consultation.getId(),
                    prescription.getDosageInstructions(), "mock_sub_" + UUID.randomUUID());
            prescriptionService.attachSubscription(prescription.getId(), subscription.getId());
        }

        auditService.log("CHECKOUT_MOCK_COMPLETED", "order", order.getId().toString(), null,
                Map.of("prescriptionId", prescription.getId().toString(), "subscription", asSubscription,
                        "note", "No Stripe key configured — payment simulated instantly"));

        return new CheckoutResponse(order.getId(), webBaseUrl + "/account/orders/" + order.getId() + "?checkout=success");
    }

    private String defaultDosageInstructions(Treatment treatment) {
        return "Standard starting dose for " + treatment.getName() + " — to be confirmed by prescriber on review.";
    }
}
