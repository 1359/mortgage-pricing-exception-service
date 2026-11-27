package com.mortgage.pricing;

import java.time.Instant;
import java.util.UUID;

public record PricingExceptionResponse(
        UUID id,
        PricingExceptionStatus status,
        int currentRevision,
        String reviewedBy,
        Instant reviewedAt,
        String mortgageApplicationId,
        String requestedBy
) {
}