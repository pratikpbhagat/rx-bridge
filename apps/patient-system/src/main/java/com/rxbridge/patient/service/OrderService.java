package com.rxbridge.patient.service;

import com.rxbridge.patient.audit.AuditService;
import com.rxbridge.patient.domain.Order;
import com.rxbridge.patient.exception.NotFoundException;
import com.rxbridge.patient.repository.OrderRepository;
import com.rxbridge.patient.security.RlsSessionConfigurer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final RlsSessionConfigurer rlsSessionConfigurer;
    private final AuditService auditService;

    public OrderService(OrderRepository orderRepository, RlsSessionConfigurer rlsSessionConfigurer, AuditService auditService) {
        this.orderRepository = orderRepository;
        this.rlsSessionConfigurer = rlsSessionConfigurer;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<Order> forPatient(UUID patientId) {
        rlsSessionConfigurer.applyForCurrentActor();
        return orderRepository.findByPatientIdOrderByCreatedAtDesc(patientId);
    }

    @Transactional(readOnly = true)
    public Order getById(UUID id) {
        rlsSessionConfigurer.applyForCurrentActor();
        return orderRepository.findById(id).orElseThrow(() -> new NotFoundException("Order not found: " + id));
    }

    @Transactional
    public Optional<Order> markPaidByCheckoutSession(String stripeCheckoutSessionId, String stripePaymentIntentId) {
        rlsSessionConfigurer.applyForCurrentActor();
        Optional<Order> maybeOrder = orderRepository.findByStripeCheckoutSessionId(stripeCheckoutSessionId);
        maybeOrder.ifPresent(order -> {
            order.setStatus(Order.Status.paid);
            order.setStripePaymentIntentId(stripePaymentIntentId);
            orderRepository.save(order);
            auditService.log("ORDER_PAID", "order", order.getId().toString(),
                    Map.of("status", "pending_payment"), Map.of("status", "paid"));
        });
        return maybeOrder;
    }
}
