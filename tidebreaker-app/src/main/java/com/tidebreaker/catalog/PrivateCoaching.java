package com.tidebreaker.catalog;

public final class PrivateCoaching extends CourseExtra {
    private final int sessions;

    public PrivateCoaching(CourseItem course, int sessions) {
        super(course);
        this.sessions = sessions;
    }

    @Override
    protected String extraName() {
        return sessions + " x 1-on-1 coaching";
    }

    @Override
    protected double extraPrice() {
        return 60.0 * sessions;
    }

    @Override
    protected int extraHours() {
        return sessions;
    }
}
