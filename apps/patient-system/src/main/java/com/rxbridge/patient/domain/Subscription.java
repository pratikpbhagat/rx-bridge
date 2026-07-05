package com.rxbridge.patient.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "subscriptions")
@Getter
@Setter
@NoArgsConstructor
public class Subscription {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "patient_id", nullable = false)
    private UUID patientId;

    @Column(name = "treatment_id", nullable = false)
    private UUID treatmentId;

    @Column(name = "originating_consultation_id", nullable = false)
    private UUID originatingConsultationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private Status status = Status.active;

    @Column(name = "billing_interval_days", nullable = false)
    private int billingIntervalDays;

    @Column(name = "current_dosage_instructions", nullable = false, columnDefinition = "TEXT")
    private String currentDosageInstructions;

    @Column(name = "next_issue_date", nullable = false)
    private LocalDate nextIssueDate;

    @Column(name = "stripe_subscription_id")
    private String stripeSubscriptionId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public enum Status {
        active, paused, cancelled
    }
}
