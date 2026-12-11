package com.tidebreaker.architecture.clientserver;

import com.tidebreaker.booking.Confirmation;

public final class BookingClient {
    private final BookingApi server;

    public BookingClient(BookingApi server) {
        this.server = server;
    }

    public void openSlot(String service, String slot, int capacity) {
        server.openSlot(service, slot, capacity);
    }

    public Confirmation book(String customer, String service, String slot) {
        return server.book(customer, service, slot);
    }
}
