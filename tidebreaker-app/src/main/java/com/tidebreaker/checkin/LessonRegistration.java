package com.tidebreaker.checkin;

public final class LessonRegistration extends AttendeeRegistration {
    @Override
    protected Attendee createAttendee(String name, String instructor) {
        return new LessonAttendee(name, instructor);
    }
}
