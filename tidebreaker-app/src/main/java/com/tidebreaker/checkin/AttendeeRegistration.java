package com.tidebreaker.checkin;

public abstract class AttendeeRegistration {
    private int registered = 0;

    protected abstract Attendee createAttendee(String name, String detail);

    public final Attendee register(String name, String detail) {
        Attendee attendee = createAttendee(name, detail);
        registered++;
        System.out.println(getClass().getSimpleName() + " #" + registered
                + ": registered " + attendee.name());
        return attendee;
    }
}
