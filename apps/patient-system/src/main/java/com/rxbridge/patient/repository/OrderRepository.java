package com.rxbridge.patient.repository;

import com.rxbridge.patient.domain.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {
    Optional<Order> findByPrescriptionId(UUID prescriptionId);
    Optional<Order> findByStripeCheckoutSessionId(String stripeCheckoutSessionId);
    List<Order> findByPatientIdOrderByCreatedAtDesc(UUID patientId);
}
