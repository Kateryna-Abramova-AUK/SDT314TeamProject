package com.tidebreaker.booking;

import java.util.ArrayList;
import java.util.List;

/** In-memory history of the booking changes observed during a shift. */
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
