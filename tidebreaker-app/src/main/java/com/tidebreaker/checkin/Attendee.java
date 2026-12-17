package com.tidebreaker.checkin;


/**
 * Design pattern: Factory Method.
 * Purpose: Attendee lets registration subclasses decide which attendee object is created.
 * Usage: Add a new registration type by extending AttendeeRegistration and implementing createAttendee.
 */
public interface Attendee {
    String name();
    void checkIn();
}
