package com.tidebreaker.checkin;

final class LessonAttendee implements Attendee {
    private final String name;
    private final String instructor;

    LessonAttendee(String name, String instructor) {
        this.name = name;
        this.instructor = instructor;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public void checkIn() {
        System.out.println(name + ": lesson attendance marked (instructor " + instructor + ")");
    }
}
