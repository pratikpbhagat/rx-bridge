package com.rxbridge.patient.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateConsultationNoteRequest(
        @NotBlank String editedText
) {
}
