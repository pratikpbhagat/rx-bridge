package com.rxbridge.dispensing.dto;

import com.rxbridge.dispensing.domain.DispensingOrder;

import java.time.Instant;
import java.util.UUID;

public record DispensingOrderResponse(
        UUID id,
        String externalOrderReference,
        String externalPrescriptionReference,
        String treatmentName,
        String dosageInstructions,
        String shippingName,
        String shippingAddress,
        String status,
        Instant receivedAt,
        Instant updatedAt
) {
    public static DispensingOrderResponse from(DispensingOrder order) {
        return new DispensingOrderResponse(
                order.getId(),
                order.getExternalOrderReference(),
                order.getExternalPrescriptionReference(),
                order.getTreatmentName(),
                order.getDosageInstructions(),
                order.getShippingName(),
                order.getShippingAddress(),
                order.getStatus().name(),
                order.getReceivedAt(),
                order.getUpdatedAt()
        );
    }
}
