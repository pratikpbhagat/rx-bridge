package com.rxbridge.patient.dto;

import com.rxbridge.patient.domain.Order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        UUID prescriptionId,
        String status,
        BigDecimal totalAmount,
        Instant createdAt
) {
    public static OrderResponse from(Order o) {
        return new OrderResponse(o.getId(), o.getPrescriptionId(), o.getStatus().name(), o.getTotalAmount(), o.getCreatedAt());
    }
}
