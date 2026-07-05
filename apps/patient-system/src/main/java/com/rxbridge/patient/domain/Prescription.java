package com.rxbridge.patient.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "prescriptions")
@Getter
@Setter
@NoArgsConstructor
public class Prescription {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "patient_id", nullable = false)
    private UUID patientId;

    @Column(name = "consultation_id", nullable = false)
    private UUID consultationId;

    @Column(name = "prescriber_id")
    private UUID prescriberId;

    @Column(name = "treatment_id", nullable = false)
    private UUID treatmentId;

    @Column(name = "subscription_id")
    private UUID subscriptionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private Status status = Status.pending_review;

    @Column(name = "dosage_instructions", nullable = false, columnDefinition = "TEXT")
    private String dosageInstructions;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "rejected_reason", columnDefinition = "TEXT")
    private String rejectedReason;

    @Enumerated(EnumType.STRING)
    @Column(name = "created_via", nullable = false)
    private CreatedVia createdVia = CreatedVia.patient_web;

    @Column(name = "created_by_staff_id")
    private UUID createdByStaffId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public enum Status {
        pending_review, approved, rejected, on_hold
    }

    public enum CreatedVia {
        patient_web, internal_tool, recurring_billing
    }
}
