package com.rxbridge.patient.dto;

import com.rxbridge.patient.domain.Treatment;

import java.math.BigDecimal;
import java.util.UUID;

public record TreatmentResponse(
        UUID id,
        String conditionCategory,
        String name,
        String description,
        String slug,
        boolean requiresIdentityCheck,
        boolean subscriptionEligible,
        BigDecimal basePrice,
        Integer billingIntervalDays
) {
    public static TreatmentResponse from(Treatment t) {
        return new TreatmentResponse(t.getId(), t.getConditionCategory(), t.getName(), t.getDescription(), t.getSlug(),
                t.isRequiresIdentityCheck(), t.isSubscriptionEligible(), t.getBasePrice(), t.getBillingIntervalDays());
    }
}
