package com.tidebreaker.booking;


/**
 * Design pattern: Observer.
 * Purpose: BookingConflictException notifies registered observers when the shared booking calendar changes.
 * Usage: Publish a BookingEvent instead of calling observers as concrete dependencies.
 */
public final class BookingConflictException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public BookingConflictException(String message) { super(message); }
}
