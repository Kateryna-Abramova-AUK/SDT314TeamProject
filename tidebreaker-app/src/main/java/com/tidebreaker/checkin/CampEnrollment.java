package com.tidebreaker.checkin;


/**
 * Design pattern: Factory Method.
 * Purpose: CampEnrollment lets registration subclasses decide which attendee object is created.
 * Usage: Add a new registration type by extending AttendeeRegistration and implementing createAttendee.
 */
final class CampEnrollment implements Attendee {
    private final String name;
    private final String camp;

    CampEnrollment(String name, String camp) { this.name = name; this.camp = camp; }

    @Override public String name() { return name; }

    @Override public void checkIn() {
        System.out.println(name + ": camper arrival logged (" + camp + ")");
    }
}
