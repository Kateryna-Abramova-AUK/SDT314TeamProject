package com.tidebreaker.booking;

import java.util.ArrayList;
import java.util.List;

/** In-memory history of the booking changes observed during a shift. */

/**
 * Design pattern: Observer.
 * Purpose: BookingActivityLog notifies registered observers when the shared booking calendar changes.
 * Usage: Publish a BookingEvent instead of calling observers as concrete dependencies.
 */
public final class BookingActivityLog implements BookingObserver {
    private final List<BookingEvent> entries = new ArrayList<>();

    @Override
    public synchronized void bookingChanged(BookingEvent event) {
        entries.add(event);
    }

    public synchronized List<BookingEvent> entries() {
        return List.copyOf(entries);
    }
}
