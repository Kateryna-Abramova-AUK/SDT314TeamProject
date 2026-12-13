package com.tidebreaker.architecture.mvc;

import com.tidebreaker.booking.Confirmation;

public final class ConsoleBookingView implements BookingView {
    @Override
    public void showConfirmation(Confirmation confirmation) {
        System.out.println("Booking " + confirmation.id() + " confirmed for " + confirmation.customer()
                + " - " + confirmation.service() + " on " + confirmation.slot());
    }
}
