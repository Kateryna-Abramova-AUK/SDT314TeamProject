package com.tidebreaker.checkin;


/**
 * Design pattern: Factory Method.
 * Purpose: CompetitionEntry lets registration subclasses decide which attendee object is created.
 * Usage: Add a new registration type by extending AttendeeRegistration and implementing createAttendee.
 */
final class CompetitionEntry implements Attendee {
    private final String name;
    private final String heat;

    CompetitionEntry(String name, String heat) { this.name = name; this.heat = heat; }

    @Override public String name() { return name; }

    @Override public void checkIn() {
        System.out.println(name + ": heat start time verified (" + heat + ")");
    }
}
