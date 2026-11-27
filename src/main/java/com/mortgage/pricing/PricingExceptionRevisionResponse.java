package com.mortgage.pricing;

import java.time.Instant;

public record PricingExceptionRevisionResponse(
        int revisionNumber,
        int discountBps,
        String reason,
        String createdBy,
        Instant createdAt,
        PricingExceptionStatus decisionStatus,
        String reviewedBy,
        Instant reviewedAt
) {}