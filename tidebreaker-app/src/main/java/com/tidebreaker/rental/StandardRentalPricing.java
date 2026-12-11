package com.tidebreaker.rental;

public final class StandardRentalPricing implements RentalPricingStrategy {
    private final PricingTier tier;

    public StandardRentalPricing(PricingTier tier) {
        this.tier = tier;
    }

    @Override
    public double apply(double basePrice) {
        return basePrice * tier.multiplier;
    }
}
