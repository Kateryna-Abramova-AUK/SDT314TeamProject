package com.tidebreaker.booking;

public record BookingEvent(BookingEventType type, String service, String slot, String customer, String bookingId) {
    public BookingEvent(BookingEventType type, String service, String slot, String customer) {
        this(type, service, slot, customer, null);
    }

    public enum BookingEventType {
        SLOT_OPENED, BOOKED, CANCELLED, COMPLETED
    }
}
