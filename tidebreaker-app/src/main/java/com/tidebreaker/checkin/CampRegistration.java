package com.tidebreaker.checkin;


/**
 * Design pattern: Factory Method.
 * Purpose: CampRegistration lets registration subclasses decide which attendee object is created.
 * Usage: Add a new registration type by extending AttendeeRegistration and implementing createAttendee.
 */
public final class CampRegistration extends AttendeeRegistration {
    @Override protected Attendee createAttendee(String name, String camp) {
        return new CampEnrollment(name, camp);
    }
}
