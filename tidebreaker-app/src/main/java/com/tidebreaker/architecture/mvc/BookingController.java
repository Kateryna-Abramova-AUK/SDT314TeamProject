package com.tidebreaker.architecture.mvc;

import com.tidebreaker.architecture.clientserver.BookingClient;
import com.tidebreaker.frontdesk.BookingSummary;
import com.tidebreaker.gear.SkillLevel;
import com.tidebreaker.notifications.Contact;


/**
 * Design pattern: MVC.
 * Purpose: BookingController separates booking actions, booking state, and console presentation.
 * Usage: Route user actions through the controller and keep display work in the view.
 */
public final class BookingController {
    private final BookingClient client;
    private final BookingView view;

    public BookingController(BookingClient client, BookingView view) {
        this.client = client;
        this.view = view;
    }

    public BookingSummary bookLesson(Contact customer, SkillLevel level, String service, String slot) {
        BookingSummary booking = client.bookLesson(customer, level, service, slot);
        view.showConfirmation(booking.confirmation());
        return booking;
    }
}
