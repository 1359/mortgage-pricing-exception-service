package com.mortgage.pricing;

public record RevisePricingExceptionRequest(
        int discountBps,
        String reason
) {
}