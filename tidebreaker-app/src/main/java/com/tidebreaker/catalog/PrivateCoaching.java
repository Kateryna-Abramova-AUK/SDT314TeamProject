package com.tidebreaker.catalog;


/**
 * Design pattern: Composite and Decorator.
 * Purpose: PrivateCoaching treats lessons, bundles, and stackable course extras through the CourseItem contract.
 * Usage: Compose bundles and add extras at runtime without changing course classes.
 */
public final class PrivateCoaching extends CourseExtra {
    private final int sessions;

    public PrivateCoaching(CourseItem course, int sessions) {
        super(course);
        this.sessions = sessions;
    }

    @Override protected String extraName()  { return sessions + " x 1-on-1 coaching"; }
    @Override protected double extraPrice() { return 60.0 * sessions; }
    @Override protected int extraHours()    { return sessions; }
}
