package com.tidebreaker.rental;

public final class OffPeakRentalPricing implements RentalPricingStrategy {
    public static final int DISCOUNT_PERCENT = 10;

    private final StandardRentalPricing standardPricing;

    public OffPeakRentalPricing(PricingTier tier) {
        this.standardPricing = new StandardRentalPricing(tier);
    }

    @Override
    public double apply(double basePrice) {
        return standardPricing.apply(basePrice) * ((100 - DISCOUNT_PERCENT) / 100.0);
    }
}
