package com.mortgage.pricing;

public record ApprovedDiscountResponse(
        String mortgageApplicationId,
        int discountBps
) {}