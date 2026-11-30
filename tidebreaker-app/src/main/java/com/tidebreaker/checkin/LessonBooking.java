package com.tidebreaker.checkin;

final class LessonBooking implements Attendee {
    private final String name;
    private final String instructor;

    LessonBooking(String name, String instructor) { this.name = name; this.instructor = instructor; }

    @Override public String name() { return name; }

    @Override public void checkIn() {
        System.out.println(name + ": lesson attendance marked (instructor " + instructor + ")");
    }
}
