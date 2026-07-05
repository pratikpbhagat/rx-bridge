package com.rxbridge.patient.dto;

import jakarta.validation.constraints.NotNull;

import java.util.Map;
import java.util.UUID;

public record SubmitConsultationRequest(
        @NotNull UUID treatmentId,
        @NotNull Map<String, Object> answers // keyed by questionId (string)
) {
}
