package com.rxbridge.patient.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "consultations")
@Getter
@Setter
@NoArgsConstructor
public class Consultation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "patient_id", nullable = false)
    private UUID patientId;

    @Column(name = "treatment_id", nullable = false)
    private UUID treatmentId;

    @Column(name = "questionnaire_version_id", nullable = false)
    private UUID questionnaireVersionId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "answers", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> answers;

    @Enumerated(EnumType.STRING)
    @Column(name = "outcome", nullable = false)
    private Outcome outcome;

    @Column(name = "stopped_reason", columnDefinition = "TEXT")
    private String stoppedReason;

    @Enumerated(EnumType.STRING)
    @Column(name = "created_via", nullable = false)
    private CreatedVia createdVia = CreatedVia.patient_web;

    @Column(name = "created_by_staff_id")
    private UUID createdByStaffId;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt = Instant.now();

    public enum Outcome {
        proceed, restricted, stopped
    }

    public enum CreatedVia {
        patient_web, internal_tool
    }
}
