package com.tidebreaker.booking;


/**
 * Design pattern: Observer.
 * Purpose: BookingEvent notifies registered observers when the shared booking calendar changes.
 * Usage: Publish a BookingEvent instead of calling observers as concrete dependencies.
 */
public record BookingEvent(BookingEventType type, String service, String slot, String customer, String bookingId) {
    public BookingEvent(BookingEventType type, String service, String slot, String customer) {
        this(type, service, slot, customer, null);
    }

    public enum BookingEventType {
        SLOT_OPENED, BOOKED, CANCELLED, COMPLETED
    }
}
