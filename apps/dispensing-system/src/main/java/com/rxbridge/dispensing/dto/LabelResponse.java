package com.rxbridge.dispensing.dto;

import com.rxbridge.dispensing.domain.Label;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record LabelResponse(
        UUID id,
        UUID dispensingOrderId,
        Map<String, Object> labelData,
        Instant generatedAt,
        Instant printedAt
) {
    public static LabelResponse from(Label label) {
        return new LabelResponse(
                label.getId(),
                label.getDispensingOrderId(),
                label.getLabelData(),
                label.getGeneratedAt(),
                label.getPrintedAt()
        );
    }
}
