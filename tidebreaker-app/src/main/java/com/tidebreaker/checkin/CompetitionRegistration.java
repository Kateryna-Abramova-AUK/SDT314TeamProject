package com.tidebreaker.checkin;

public final class CompetitionRegistration extends AttendeeRegistration {
    @Override
    protected Attendee createAttendee(String name, String heat) {
        return new CompetitionEntry(name, heat);
    }
}
