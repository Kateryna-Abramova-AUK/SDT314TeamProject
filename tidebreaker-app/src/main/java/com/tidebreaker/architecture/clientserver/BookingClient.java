package com.tidebreaker.architecture.clientserver;

import com.tidebreaker.frontdesk.BookingSummary;
import com.tidebreaker.gear.SkillLevel;
import com.tidebreaker.notifications.Contact;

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
