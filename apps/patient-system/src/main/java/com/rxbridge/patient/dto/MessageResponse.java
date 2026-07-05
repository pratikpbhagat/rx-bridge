package com.rxbridge.patient.dto;

import com.rxbridge.patient.domain.Message;

import java.time.Instant;
import java.util.UUID;

public record MessageResponse(
        UUID id,
        UUID staffId,
        String senderType,
        String body,
        Instant createdAt
) {
    public static MessageResponse from(Message m) {
        return new MessageResponse(m.getId(), m.getStaffId(), m.getSenderType().name(), m.getBody(), m.getCreatedAt());
    }
}
