package com.tidebreaker.architecture.mvc;

import com.tidebreaker.booking.BookingSystem;
import com.tidebreaker.booking.Confirmation;

public final class BookingController {
    private final BookingSystem model;
    private final BookingView view;

    public BookingController(BookingSystem model, BookingView view) {
        this.model = model;
        this.view = view;
    }

    public Confirmation book(String customer, String service, String slot) {
        Confirmation confirmation = model.book(customer, service, slot);
        view.showConfirmation(confirmation);
        return confirmation;
    }
}
