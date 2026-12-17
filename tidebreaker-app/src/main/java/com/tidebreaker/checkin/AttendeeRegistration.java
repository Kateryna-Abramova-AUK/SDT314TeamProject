package com.tidebreaker.checkin;


/**
 * Design pattern: Factory Method.
 * Purpose: AttendeeRegistration lets registration subclasses decide which attendee object is created.
 * Usage: Add a new registration type by extending AttendeeRegistration and implementing createAttendee.
 */
public abstract class AttendeeRegistration {
    private int registrationCount;

    protected abstract Attendee createAttendee(String name, String detail);

    public final Attendee register(String name, String detail) {
        Attendee attendee = createAttendee(name, detail);
        registrationCount++;
        System.out.println("Registered " + attendee.name() + " (registration #" + registrationCount + ")");
        return attendee;
    }
}
