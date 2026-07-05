package com.rxbridge.patient.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CheckoutRequest(
        @NotNull UUID treatmentId,
        boolean subscribe
) {
}
