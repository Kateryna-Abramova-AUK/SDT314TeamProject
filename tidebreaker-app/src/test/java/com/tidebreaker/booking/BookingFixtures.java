package com.tidebreaker.booking;

import com.tidebreaker.inventory.EquipmentInventory;

public final class BookingFixtures {
    private BookingFixtures() { }

    public static BookingSystem emptyCalendar(EquipmentInventory inventory) {
        return new BookingSystem(inventory);
    }
}
