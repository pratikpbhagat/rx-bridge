package com.rxbridge.dispensing.dto;

import com.rxbridge.dispensing.domain.Dispatch;

import java.time.Instant;
import java.util.UUID;

public record DispatchResponse(
        UUID id,
        UUID dispensingOrderId,
        String courier,
        String trackingNumber,
        Instant dispatchedAt,
        String deliveryStatus
) {
    public static DispatchResponse from(Dispatch dispatch) {
        return new DispatchResponse(
                dispatch.getId(),
                dispatch.getDispensingOrderId(),
                dispatch.getCourier(),
                dispatch.getTrackingNumber(),
                dispatch.getDispatchedAt(),
                dispatch.getDeliveryStatus().name()
        );
    }
}
