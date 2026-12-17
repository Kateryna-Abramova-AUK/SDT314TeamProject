package com.tidebreaker.architecture.mvc;

import com.tidebreaker.booking.Confirmation;


/**
 * Design pattern: MVC.
 * Purpose: ConsoleBookingView separates booking actions, booking state, and console presentation.
 * Usage: Route user actions through the controller and keep display work in the view.
 */
public final class ConsoleBookingView implements BookingView {
    @Override
    public void showConfirmation(Confirmation confirmation) {
        System.out.println("Booking " + confirmation.id() + " confirmed for " + confirmation.customer()
                + " - " + confirmation.service() + " on " + confirmation.slot());
    }
}
