package com.rxbridge.patient.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "subscription_adjustment_requests")
@Getter
@Setter
@NoArgsConstructor
public class SubscriptionAdjustmentRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "subscription_id", nullable = false)
    private UUID subscriptionId;

    @Column(name = "requested_by_patient_id")
    private UUID requestedByPatientId;

    @Column(name = "requested_by_staff_id")
    private UUID requestedByStaffId;

    @Column(name = "requested_change", nullable = false, columnDefinition = "TEXT")
    private String requestedChange;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private Status status = Status.pending;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public enum Status {
        pending, approved, rejected
    }
}
