package com.tidebreaker.checkin;

public final class CampRegistration extends AttendeeRegistration {
    @Override
    protected Attendee createAttendee(String name, String camp) {
        return new CampEnrollment(name, camp);
    }
}
