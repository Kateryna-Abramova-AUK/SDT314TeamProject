package com.tidebreaker.architecture.clientserver;

import com.tidebreaker.frontdesk.BookingSummary;
import com.tidebreaker.gear.SkillLevel;
import com.tidebreaker.notifications.Contact;


/**
 * Design pattern: Client-Server.
 * Purpose: BookingClient separates the caller-facing booking contract from the server implementation.
 * Usage: Call the API through BookingClient or implement it for a new server transport.
 */
public final class BookingClient {
    private final BookingApi server;

    public BookingClient(BookingApi server) {
        this.server = server;
    }

    public void openSlot(String service, String slot, int capacity) {
        server.openSlot(service, slot, capacity);
    }

    public BookingSummary bookLesson(Contact customer, SkillLevel level, String service, String slot) {
        return server.bookLesson(customer, level, service, slot);
    }
}
