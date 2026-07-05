package com.rxbridge.patient.dispensing;

public record DispensingOrderApiResponse(
        String id,
        String externalOrderReference,
        String status
) {
}
