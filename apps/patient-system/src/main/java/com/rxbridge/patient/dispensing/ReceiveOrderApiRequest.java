package com.rxbridge.patient.dispensing;

public record ReceiveOrderApiRequest(
        String externalOrderReference,
        String externalPrescriptionReference,
        String treatmentName,
        String dosageInstructions,
        String shippingName,
        String shippingAddress
) {
}
