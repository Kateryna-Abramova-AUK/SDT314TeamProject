package com.tidebreaker.catalog;

import java.util.Locale;

public final class Lesson implements CourseItem {
    private final String name;
    private final int hours;
    private final double price;

    public Lesson(String name, int hours, double price) {
        this.name = name;
        this.hours = hours;
        this.price = price;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public double price() {
        return price;
    }

    @Override
    public int hours() {
        return hours;
    }

    @Override
    public String outline(String indent) {
        return String.format(Locale.US, "%s- %s (%d h) $%.2f%n", indent, name, hours, price);
    }
}
