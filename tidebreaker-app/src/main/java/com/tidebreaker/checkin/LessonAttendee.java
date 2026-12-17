package com.tidebreaker.checkin;


/**
 * Design pattern: Factory Method.
 * Purpose: LessonAttendee lets registration subclasses decide which attendee object is created.
 * Usage: Add a new registration type by extending AttendeeRegistration and implementing createAttendee.
 */
final class LessonAttendee implements Attendee {
    private final String name;
    private final String instructor;

    LessonAttendee(String name, String instructor) { this.name = name; this.instructor = instructor; }

    @Override public String name() { return name; }

    @Override public void checkIn() {
        System.out.println(name + ": lesson attendance marked (instructor " + instructor + ")");
    }
}
