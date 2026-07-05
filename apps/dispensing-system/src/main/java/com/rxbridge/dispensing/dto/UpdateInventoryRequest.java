package com.rxbridge.dispensing.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record UpdateInventoryRequest(
        @NotNull @PositiveOrZero Integer quantityOnHand,
        @NotNull @PositiveOrZero Integer reorderThreshold
) {
}
