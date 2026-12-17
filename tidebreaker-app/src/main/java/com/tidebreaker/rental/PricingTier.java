package com.tidebreaker.rental;


/**
 * Design pattern: Builder and Strategy.
 * Purpose: PricingTier assembles validated rental orders while swapping pricing algorithms independently.
 * Usage: Use RentalOrderBuilder for order options and RentalPricingStrategy for the calculation.
 */
public enum PricingTier {
    HOURLY(1), DAILY(4), WEEKLY(20);

    final int multiplier;

    PricingTier(int multiplier) { this.multiplier = multiplier; }
}
