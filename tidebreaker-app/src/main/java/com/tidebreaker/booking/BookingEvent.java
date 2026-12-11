package com.tidebreaker.booking;

public record BookingEvent(BookingEventType type, String service, String slot, String customer) {
    public enum BookingEventType {
        SLOT_OPENED, BOOKED, CANCELLED
    }
}
