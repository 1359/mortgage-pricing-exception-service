package com.mortgage.pricing;

public record CreatePricingExceptionRequest(
        String mortgageApplicationId,
        int discountBps,
        String reason
) {
}
