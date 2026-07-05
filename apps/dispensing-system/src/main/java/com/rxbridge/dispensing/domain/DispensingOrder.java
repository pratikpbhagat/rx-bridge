package com.rxbridge.dispensing.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "dispensing_orders")
@Getter
@Setter
@NoArgsConstructor
public class DispensingOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "external_order_reference", nullable = false, unique = true)
    private String externalOrderReference;

    @Column(name = "external_prescription_reference", nullable = false)
    private String externalPrescriptionReference;

    @Column(name = "treatment_name", nullable = false)
    private String treatmentName;

    @Column(name = "dosage_instructions", nullable = false, columnDefinition = "TEXT")
    private String dosageInstructions;

    @Column(name = "shipping_name", nullable = false)
    private String shippingName;

    @Column(name = "shipping_address", nullable = false, columnDefinition = "TEXT")
    private String shippingAddress;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private DispensingOrderStatus status = DispensingOrderStatus.received;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();
}
