package com.rxbridge.patient.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Map;
import java.util.UUID;

/**
 * Staff-restricted tool for creating a consultations + prescriptions + orders
 * chain for patients handled outside the normal website flow (phone
 * consultations, exceptional cases). Still writes through the same tables
 * and audit log as the normal flow — created_via/created_by flag it, it is
 * not a parallel unaudited path.
 */
public record InternalOrderCreateRequest(
        @NotNull UUID patientId,
        @NotNull UUID treatmentId,
        @NotNull Map<String, Object> answers,
        @NotBlank String dosageInstructions
) {
}
