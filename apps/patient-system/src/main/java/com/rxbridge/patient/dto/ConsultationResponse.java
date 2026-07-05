package com.rxbridge.patient.dto;

import com.rxbridge.patient.domain.Consultation;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ConsultationResponse(
        UUID id,
        UUID treatmentId,
        String outcome,
        String stoppedReason,
        List<UUID> additionalVisibleQuestionIds,
        Instant submittedAt
) {
    public static ConsultationResponse from(Consultation c, List<UUID> additionalVisibleQuestionIds) {
        return new ConsultationResponse(c.getId(), c.getTreatmentId(), c.getOutcome().name(), c.getStoppedReason(),
                additionalVisibleQuestionIds, c.getSubmittedAt());
    }
}
