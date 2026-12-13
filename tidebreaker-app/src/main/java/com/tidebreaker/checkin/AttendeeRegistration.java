package com.tidebreaker.checkin;

public abstract class AttendeeRegistration {
    private int registrationCount;

    protected abstract Attendee createAttendee(String name, String detail);

    public final Attendee register(String name, String detail) {
        Attendee attendee = createAttendee(name, detail);
        registrationCount++;
        System.out.println("Registered " + attendee.name() + " (registration #" + registrationCount + ")");
        return attendee;
    }
}
