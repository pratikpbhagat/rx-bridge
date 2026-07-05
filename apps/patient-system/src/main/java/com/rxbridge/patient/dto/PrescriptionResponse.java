package com.rxbridge.patient.dto;

import com.rxbridge.patient.domain.Prescription;

import java.time.Instant;
import java.util.UUID;

public record PrescriptionResponse(
        UUID id,
        UUID patientId,
        UUID consultationId,
        UUID prescriberId,
        UUID treatmentId,
        UUID subscriptionId,
        String status,
        String dosageInstructions,
        Instant approvedAt,
        String rejectedReason,
        String createdVia,
        Instant createdAt
) {
    public static PrescriptionResponse from(Prescription p) {
        return new PrescriptionResponse(p.getId(), p.getPatientId(), p.getConsultationId(), p.getPrescriberId(),
                p.getTreatmentId(), p.getSubscriptionId(), p.getStatus().name(), p.getDosageInstructions(),
                p.getApprovedAt(), p.getRejectedReason(), p.getCreatedVia().name(), p.getCreatedAt());
    }
}
