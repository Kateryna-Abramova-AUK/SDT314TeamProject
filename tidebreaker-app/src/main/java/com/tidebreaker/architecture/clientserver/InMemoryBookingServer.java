package com.tidebreaker.architecture.clientserver;

import com.tidebreaker.booking.BookingSystem;
import com.tidebreaker.booking.Confirmation;

public final class InMemoryBookingServer implements BookingApi {
    private final BookingSystem bookingSystem = BookingSystem.getInstance();

    @Override
    public void openSlot(String service, String slot, int capacity) {
        bookingSystem.openSlot(service, slot, capacity);
    }

    @Override
    public Confirmation book(String customer, String service, String slot) {
        return bookingSystem.book(customer, service, slot);
    }
}
