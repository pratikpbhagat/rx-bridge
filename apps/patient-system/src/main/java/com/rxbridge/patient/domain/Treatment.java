package com.rxbridge.patient.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "treatments")
@Getter
@Setter
@NoArgsConstructor
public class Treatment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "condition_category", nullable = false)
    private String conditionCategory;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "slug", nullable = false, unique = true)
    private String slug;

    @Column(name = "requires_consultation", nullable = false)
    private boolean requiresConsultation = true;

    @Column(name = "requires_identity_check", nullable = false)
    private boolean requiresIdentityCheck;

    @Column(name = "is_subscription_eligible", nullable = false)
    private boolean subscriptionEligible;

    @Column(name = "base_price", nullable = false)
    private BigDecimal basePrice;

    @Column(name = "billing_interval_days")
    private Integer billingIntervalDays;

    @Column(name = "auto_approve_recurring", nullable = false)
    private boolean autoApproveRecurring;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}
