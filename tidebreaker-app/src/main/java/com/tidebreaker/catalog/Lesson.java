package com.tidebreaker.catalog;

import java.util.Locale;


/**
 * Design pattern: Composite and Decorator.
 * Purpose: Lesson treats lessons, bundles, and stackable course extras through the CourseItem contract.
 * Usage: Compose bundles and add extras at runtime without changing course classes.
 */
public final class Lesson implements CourseItem {
    private final String name;
    private final int hours;
    private final double price;

    public Lesson(String name, int hours, double price) {
        this.name = name;
        this.hours = hours;
        this.price = price;
    }

    @Override public String name()  { return name; }
    @Override public double price() { return price; }
    @Override public int hours()    { return hours; }

    @Override public String outline(String indent) {
        return String.format(Locale.US, "%s- %s (%d h) $%.2f%n", indent, name, hours, price);
    }
}
