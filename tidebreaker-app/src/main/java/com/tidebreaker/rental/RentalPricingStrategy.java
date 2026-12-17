package com.tidebreaker.rental;

@FunctionalInterface

/**
 * Design pattern: Builder and Strategy.
 * Purpose: RentalPricingStrategy assembles validated rental orders while swapping pricing algorithms independently.
 * Usage: Use RentalOrderBuilder for order options and RentalPricingStrategy for the calculation.
 */
public interface RentalPricingStrategy {
    /** Calculates the final price from the sum of the selected equipment and add-ons. */
    double apply(double basePrice);
}
