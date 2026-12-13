package com.tidebreaker.rental;

public final class OffPeakRentalPricing implements RentalPricingStrategy {
    private final StandardRentalPricing standardPricing;

    public OffPeakRentalPricing(PricingTier tier) {
        this.standardPricing = new StandardRentalPricing(tier);
    }

    @Override
    public double apply(double basePrice) {
        return standardPricing.apply(basePrice) * 0.90;
    }
}
