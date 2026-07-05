package com.rxbridge.patient.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateAdjustmentRequest(
        @NotBlank String requestedChange
) {
}
