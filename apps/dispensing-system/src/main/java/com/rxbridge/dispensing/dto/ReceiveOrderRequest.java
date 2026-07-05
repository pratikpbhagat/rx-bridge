package com.rxbridge.dispensing.dto;

import jakarta.validation.constraints.NotBlank;

public record ReceiveOrderRequest(
        @NotBlank String externalOrderReference,
        @NotBlank String externalPrescriptionReference,
        @NotBlank String treatmentName,
        @NotBlank String dosageInstructions,
        @NotBlank String shippingName,
        @NotBlank String shippingAddress
) {
}
