package com.tidebreaker.catalog;

import java.util.Locale;

/** An optional add-on wrapped around any course item; extras can be stacked. */

/**
 * Design pattern: Composite and Decorator.
 * Purpose: CourseExtra treats lessons, bundles, and stackable course extras through the CourseItem contract.
 * Usage: Compose bundles and add extras at runtime without changing course classes.
 */
public abstract class CourseExtra implements CourseItem {
    protected final CourseItem course;

    protected CourseExtra(CourseItem course) {
        this.course = course;
    }

    protected abstract String extraName();
    protected abstract double extraPrice();
    protected int extraHours() { return 0; }

    @Override public String name()  { return course.name() + " + " + extraName(); }
    @Override public double price() { return course.price() + extraPrice(); }
    @Override public int hours()    { return course.hours() + extraHours(); }

    @Override public String outline(String indent) {
        return course.outline(indent)
                + String.format(Locale.US, "%s* extra: %s $%.2f%n", indent, extraName(), extraPrice());
    }
}
