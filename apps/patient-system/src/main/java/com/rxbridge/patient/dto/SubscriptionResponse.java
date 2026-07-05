package com.rxbridge.patient.dto;

import com.rxbridge.patient.domain.Subscription;

import java.time.LocalDate;
import java.util.UUID;

public record SubscriptionResponse(
        UUID id,
        UUID treatmentId,
        String status,
        int billingIntervalDays,
        String currentDosageInstructions,
        LocalDate nextIssueDate
) {
    public static SubscriptionResponse from(Subscription s) {
        return new SubscriptionResponse(s.getId(), s.getTreatmentId(), s.getStatus().name(),
                s.getBillingIntervalDays(), s.getCurrentDosageInstructions(), s.getNextIssueDate());
    }
}
