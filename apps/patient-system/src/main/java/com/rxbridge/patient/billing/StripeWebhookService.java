package com.rxbridge.patient.billing;

import com.rxbridge.patient.domain.Order;
import com.rxbridge.patient.domain.Prescription;
import com.rxbridge.patient.security.RlsSessionConfigurer;
import com.rxbridge.patient.service.OrderService;
import com.rxbridge.patient.service.PrescriptionService;
import com.rxbridge.patient.service.SubscriptionService;
import com.stripe.model.Event;
import com.stripe.model.Invoice;
import com.stripe.model.StripeObject;
import com.stripe.model.checkout.Session;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Handles the two Stripe events that drive Section 3.3's recurring-billing
 * workflow: the initial subscription checkout, and each subsequent renewal.
 */
@Service
public class StripeWebhookService {

    private final OrderService orderService;
    private final PrescriptionService prescriptionService;
    private final SubscriptionService subscriptionService;
    private final RlsSessionConfigurer rlsSessionConfigurer;

    public StripeWebhookService(OrderService orderService, PrescriptionService prescriptionService,
                                 SubscriptionService subscriptionService, RlsSessionConfigurer rlsSessionConfigurer) {
        this.orderService = orderService;
        this.prescriptionService = prescriptionService;
        this.subscriptionService = subscriptionService;
        this.rlsSessionConfigurer = rlsSessionConfigurer;
    }

    public void handle(Event event) {
        rlsSessionConfigurer.runAsSystem(() -> {
            switch (event.getType()) {
                case "checkout.session.completed" -> handleCheckoutCompleted(event);
                case "invoice.payment_succeeded" -> handleInvoicePaymentSucceeded(event);
                default -> { /* not a workflow-relevant event type */ }
            }
            return null;
        });
    }

    private void handleCheckoutCompleted(Event event) {
        Optional<StripeObject> deserialized = event.getDataObjectDeserializer().getObject();
        if (deserialized.isEmpty() || !(deserialized.get() instanceof Session session)) {
            return;
        }

        Optional<Order> maybeOrder = orderService.markPaidByCheckoutSession(session.getId(), session.getPaymentIntent());
        if (maybeOrder.isEmpty()) {
            return;
        }
        Order order = maybeOrder.get();

        if ("subscription".equals(session.getMode()) && session.getSubscription() != null) {
            Prescription prescription = prescriptionService.getById(order.getPrescriptionId());
            var subscription = subscriptionService.createFromCheckout(
                    prescription.getPatientId(), prescription.getTreatmentId(), prescription.getConsultationId(),
                    prescription.getDosageInstructions(), session.getSubscription());
            prescriptionService.attachSubscription(prescription.getId(), subscription.getId());
        }
    }

    private void handleInvoicePaymentSucceeded(Event event) {
        Optional<StripeObject> deserialized = event.getDataObjectDeserializer().getObject();
        if (deserialized.isEmpty() || !(deserialized.get() instanceof Invoice invoice)) {
            return;
        }
        // The first invoice of a subscription (billing_reason=subscription_create)
        // is already handled by checkout.session.completed above; only
        // subsequent renewals should generate a new prescription cycle.
        String subscriptionId = invoice.getParent() != null && invoice.getParent().getSubscriptionDetails() != null
                ? invoice.getParent().getSubscriptionDetails().getSubscription()
                : null;
        if (subscriptionId == null || !"subscription_cycle".equals(invoice.getBillingReason())) {
            return;
        }
        subscriptionService.generateNextCycle(subscriptionId);
    }
}
