package com.tidebreaker.rental;

@FunctionalInterface
public interface RentalPricingStrategy {
    double apply(double basePrice);
}
