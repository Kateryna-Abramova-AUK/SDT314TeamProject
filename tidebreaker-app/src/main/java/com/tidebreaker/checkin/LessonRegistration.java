package com.tidebreaker.checkin;


/**
 * Design pattern: Factory Method.
 * Purpose: LessonRegistration lets registration subclasses decide which attendee object is created.
 * Usage: Add a new registration type by extending AttendeeRegistration and implementing createAttendee.
 */
public final class LessonRegistration extends AttendeeRegistration {
    @Override protected Attendee createAttendee(String name, String instructor) {
        return new LessonAttendee(name, instructor);
    }
}
