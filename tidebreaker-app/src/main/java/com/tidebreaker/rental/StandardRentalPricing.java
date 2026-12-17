package com.tidebreaker.rental;

import java.util.Objects;


/**
 * Design pattern: Builder and Strategy.
 * Purpose: StandardRentalPricing assembles validated rental orders while swapping pricing algorithms independently.
 * Usage: Use RentalOrderBuilder for order options and RentalPricingStrategy for the calculation.
 */
public final class StandardRentalPricing implements RentalPricingStrategy {
    private final PricingTier tier;

    public StandardRentalPricing(PricingTier tier) {
        this.tier = Objects.requireNonNull(tier, "Pricing tier is required");
    }

    @Override
    public double apply(double basePrice) {
        return basePrice * tier.multiplier;
    }
}
