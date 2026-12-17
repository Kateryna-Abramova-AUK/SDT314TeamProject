package com.tidebreaker.architecture.mvc;

import com.tidebreaker.booking.Confirmation;


/**
 * Design pattern: MVC.
 * Purpose: BookingView separates booking actions, booking state, and console presentation.
 * Usage: Route user actions through the controller and keep display work in the view.
 */
public interface BookingView {
    void showConfirmation(Confirmation confirmation);
}
