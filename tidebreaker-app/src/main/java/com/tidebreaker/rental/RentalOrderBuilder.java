package com.tidebreaker.rental;


/**
 * Design pattern: Builder and Strategy.
 * Purpose: RentalOrderBuilder assembles validated rental orders while swapping pricing algorithms independently.
 * Usage: Use RentalOrderBuilder for order options and RentalPricingStrategy for the calculation.
 */
public final class RentalOrderBuilder {
    private static final double BOARD = 25, WETSUIT = 15, LEASH = 5,
            FINS = 8, ROOF_RACK = 10, INSURANCE = 12;

    final String customer;
    final PricingTier tier;
    String board, wetsuit, leash, fins;
    boolean roofRack, insurance;
    private RentalPricingStrategy pricing;

    public RentalOrderBuilder(String customer, PricingTier tier) {
        if (customer == null || customer.isBlank() || tier == null) {
            throw new IllegalArgumentException("Customer and pricing tier are required");
        }
        this.customer = customer;
        this.tier = tier;
        this.pricing = new StandardRentalPricing(tier);
    }

    public RentalOrderBuilder withPricingStrategy(RentalPricingStrategy pricing) {
        if (pricing == null) {
            throw new IllegalArgumentException("Pricing strategy is required");
        }
        this.pricing = pricing;
        return this;
    }

    public RentalOrderBuilder addBoard(String board)     { this.board = board; return this; }
    public RentalOrderBuilder addWetsuit(String wetsuit) { this.wetsuit = wetsuit; return this; }
    public RentalOrderBuilder addLeash(String leash)     { this.leash = leash; return this; }
    public RentalOrderBuilder addFins(String fins)       { this.fins = fins; return this; }
    public RentalOrderBuilder addRoofRack()              { this.roofRack = true; return this; }
    public RentalOrderBuilder addInsurance()             { this.insurance = true; return this; }

    public RentalOrder build() {
        if (board == null && wetsuit == null) {
            throw new IllegalStateException("Order needs at least a board or a wetsuit");
        }
        if (roofRack && board == null) {
            throw new IllegalStateException("Roof rack needs a board to carry");
        }
        if (blank(board) || blank(wetsuit) || blank(leash) || blank(fins)) {
            throw new IllegalStateException("Equipment descriptions must not be blank");
        }
        double base = 0;
        if (board != null)   base += BOARD;
        if (wetsuit != null) base += WETSUIT;
        if (leash != null)   base += LEASH;
        if (fins != null)    base += FINS;
        if (roofRack)        base += ROOF_RACK;
        if (insurance)       base += INSURANCE;
        double total = pricing.apply(base);
        if (!Double.isFinite(total) || total < 0) {
            throw new IllegalStateException("Rental price must be finite and non-negative");
        }
        return new RentalOrder(this, total);
    }

    private static boolean blank(String description) {
        return description != null && description.isBlank();
    }
}
