package com.tidebreaker.rental;

import com.tidebreaker.gear.GearKit;

public final class RentalPackages {
    private RentalPackages() { }

    // Previous approach: the board line was taken from the gear kit (kit.board().describe()).
    // Issue: that text was not the board actually handed out, so order and board could differ.
    // Fix: the caller passes the description of the checked-out board (null if none is free).
    public static RentalOrderBuilder fromKit(String customer, PricingTier tier, GearKit kit, String board) {
        RentalOrderBuilder order = new RentalOrderBuilder(customer, tier)
                .addWetsuit(kit.wetsuit().describe())
                .addLeash(kit.leash().describe());
        return board == null ? order : order.addBoard(board);
    }
}
