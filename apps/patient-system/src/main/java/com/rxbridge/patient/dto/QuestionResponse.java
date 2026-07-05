package com.rxbridge.patient.dto;

import com.rxbridge.patient.domain.QuestionnaireQuestion;

import java.util.List;
import java.util.UUID;

public record QuestionResponse(
        UUID id,
        String questionText,
        String questionType,
        List<String> options,
        int displayOrder
) {
    public static QuestionResponse from(QuestionnaireQuestion q) {
        return new QuestionResponse(q.getId(), q.getQuestionText(), q.getQuestionType().name(), q.getOptions(), q.getDisplayOrder());
    }
}
