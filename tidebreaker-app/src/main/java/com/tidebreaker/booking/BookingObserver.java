package com.tidebreaker.booking;

@FunctionalInterface
public interface BookingObserver {
    void bookingChanged(BookingEvent event);
}
