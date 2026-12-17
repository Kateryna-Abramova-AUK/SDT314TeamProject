package com.tidebreaker.checkin;


/**
 * Design pattern: Factory Method.
 * Purpose: CompetitionRegistration lets registration subclasses decide which attendee object is created.
 * Usage: Add a new registration type by extending AttendeeRegistration and implementing createAttendee.
 */
public final class CompetitionRegistration extends AttendeeRegistration {
    @Override protected Attendee createAttendee(String name, String heat) {
        return new CompetitionEntry(name, heat);
    }
}
