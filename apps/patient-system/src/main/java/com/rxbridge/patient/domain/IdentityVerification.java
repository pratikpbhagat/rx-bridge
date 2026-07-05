package com.rxbridge.patient.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "identity_verifications")
@Getter
@Setter
@NoArgsConstructor
public class IdentityVerification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "patient_id", nullable = false)
    private UUID patientId;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_type", nullable = false)
    private VerificationType verificationType;

    @Column(name = "provider_reference_id", nullable = false)
    private String providerReferenceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private Status status = Status.pending;

    @Column(name = "provider", nullable = false)
    private String provider;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    public enum VerificationType {
        document, liveness_check
    }

    public enum Status {
        pending, passed, failed
    }
}
