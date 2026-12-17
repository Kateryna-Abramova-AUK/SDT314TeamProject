package com.tidebreaker.rental;

import com.tidebreaker.inventory.EquipmentInventory;

/** A priced order and the checkout it can close. */

/**
 * Design pattern: Builder and Strategy.
 * Purpose: BoardRental assembles validated rental orders while swapping pricing algorithms independently.
 * Usage: Use RentalOrderBuilder for order options and RentalPricingStrategy for the calculation.
 */
public final class BoardRental {
    private final RentalOrder order;
    private final EquipmentInventory.Checkout checkout;
    private final EquipmentInventory inventory;

    BoardRental(RentalOrder order, EquipmentInventory.Checkout checkout, EquipmentInventory inventory) {
        this.order = order;
        this.checkout = checkout;
        this.inventory = inventory;
    }

    public RentalOrder order() { return order; }
    public String boardId() { return checkout.boardId(); }

    public boolean returnBoard(boolean conditionOk) {
        return inventory.checkIn(checkout, conditionOk);
    }
}
