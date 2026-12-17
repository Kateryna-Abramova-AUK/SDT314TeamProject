package com.tidebreaker.booking;

@FunctionalInterface

/**
 * Design pattern: Observer.
 * Purpose: BookingObserver notifies registered observers when the shared booking calendar changes.
 * Usage: Publish a BookingEvent instead of calling observers as concrete dependencies.
 */
public interface BookingObserver {
    /** Reacts to a change after the calendar and any associated rental have been updated. */
    void bookingChanged(BookingEvent event);
}
