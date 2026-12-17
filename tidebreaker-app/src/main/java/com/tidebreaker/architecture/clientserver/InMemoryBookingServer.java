package com.tidebreaker.architecture.clientserver;

import com.tidebreaker.frontdesk.BookingSummary;
import com.tidebreaker.frontdesk.FrontDesk;
import com.tidebreaker.gear.SkillLevel;
import com.tidebreaker.notifications.Contact;


/**
 * Design pattern: Client-Server.
 * Purpose: InMemoryBookingServer separates the caller-facing booking contract from the server implementation.
 * Usage: Call the API through BookingClient or implement it for a new server transport.
 */
public final class InMemoryBookingServer implements BookingApi {
    private final FrontDesk frontDesk;

    public InMemoryBookingServer(FrontDesk frontDesk) {
        this.frontDesk = frontDesk;
    }

    @Override
    public void openSlot(String service, String slot, int capacity) {
        frontDesk.openSlot(service, slot, capacity);
    }

    @Override
    public BookingSummary bookLesson(Contact customer, SkillLevel level, String service, String slot) {
        return frontDesk.bookLesson(customer, level, service, slot);
    }
}
