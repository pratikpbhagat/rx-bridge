package com.rxbridge.patient.dto;

import com.rxbridge.patient.domain.ConsultationNote;

import java.time.Instant;
import java.util.UUID;

public record ConsultationNoteResponse(
        UUID id,
        UUID consultationId,
        String autoDraftedText,
        String prescriberEditedText,
        UUID editedBy,
        Instant editedAt
) {
    public static ConsultationNoteResponse from(ConsultationNote n) {
        return new ConsultationNoteResponse(n.getId(), n.getConsultationId(), n.getAutoDraftedText(),
                n.getPrescriberEditedText(), n.getEditedBy(), n.getEditedAt());
    }
}
