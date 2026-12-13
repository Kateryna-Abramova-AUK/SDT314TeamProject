package com.tidebreaker.rental;

import java.util.Objects;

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
