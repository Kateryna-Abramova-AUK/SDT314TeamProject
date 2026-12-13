package com.tidebreaker.rental;

@FunctionalInterface
public interface RentalPricingStrategy {
    /** Calculates the final price from the sum of the selected equipment and add-ons. */
    double apply(double basePrice);
}
