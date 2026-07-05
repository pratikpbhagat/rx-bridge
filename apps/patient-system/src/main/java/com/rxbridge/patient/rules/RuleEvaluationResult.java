package com.rxbridge.patient.rules;

import com.rxbridge.patient.domain.Consultation;

import java.util.List;
import java.util.UUID;

public record RuleEvaluationResult(
        Consultation.Outcome outcome,
        String stoppedReason,
        List<UUID> additionalVisibleQuestionIds
) {
}
