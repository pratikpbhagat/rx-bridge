package com.rxbridge.patient.dto;

import java.util.List;
import java.util.UUID;

public record QuestionnaireResponse(
        UUID id,
        UUID treatmentId,
        int version,
        List<QuestionResponse> questions
) {
}
