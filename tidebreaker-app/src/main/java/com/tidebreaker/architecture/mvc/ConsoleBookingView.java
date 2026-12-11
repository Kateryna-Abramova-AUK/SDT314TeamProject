package com.tidebreaker.architecture.mvc;

import com.tidebreaker.booking.Confirmation;

public final class ConsoleBookingView implements BookingView {
    @Override
    public void showConfirmation(Confirmation confirmation) {
        System.out.println("MVC view: " + confirmation);
    }
}
