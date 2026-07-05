package com.rxbridge.patient.dto;

import com.rxbridge.patient.domain.SubscriptionAdjustmentRequest;

import java.time.Instant;
import java.util.UUID;

public record AdjustmentRequestResponse(
        UUID id,
        UUID subscriptionId,
        String requestedChange,
        String status,
        UUID reviewedBy,
        Instant reviewedAt,
        Instant createdAt
) {
    public static AdjustmentRequestResponse from(SubscriptionAdjustmentRequest r) {
        return new AdjustmentRequestResponse(r.getId(), r.getSubscriptionId(), r.getRequestedChange(),
                r.getStatus().name(), r.getReviewedBy(), r.getReviewedAt(), r.getCreatedAt());
    }
}
