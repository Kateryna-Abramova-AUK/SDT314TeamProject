package com.tidebreaker.booking;

@FunctionalInterface
public interface BookingObserver {
    /** Reacts to a change after the calendar and any associated rental have been updated. */
    void bookingChanged(BookingEvent event);
}
