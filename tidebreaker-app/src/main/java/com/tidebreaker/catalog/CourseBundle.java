package com.tidebreaker.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A program made of lessons and/or smaller programs, sold at a bundle discount. */

/**
 * Design pattern: Composite and Decorator.
 * Purpose: CourseBundle treats lessons, bundles, and stackable course extras through the CourseItem contract.
 * Usage: Compose bundles and add extras at runtime without changing course classes.
 */
public final class CourseBundle implements CourseItem {
    private final String name;
    private final double discountPercent;
    private final List<CourseItem> items = new ArrayList<>();

    public CourseBundle(String name, double discountPercent) {
        if (discountPercent < 0 || discountPercent >= 100) {
            throw new IllegalArgumentException("Discount must be between 0 and 100");
        }
        this.name = name;
        this.discountPercent = discountPercent;
    }

    public CourseBundle add(CourseItem item) {
        items.add(item);
        return this;
    }

    @Override public String name() { return name; }

    @Override public double price() {
        double sum = 0;
        for (CourseItem item : items) {
            sum += item.price();
        }
        return sum * (1 - discountPercent / 100);
    }

    @Override public int hours() {
        int sum = 0;
        for (CourseItem item : items) {
            sum += item.hours();
        }
        return sum;
    }

    @Override public String outline(String indent) {
        StringBuilder sb = new StringBuilder(String.format(Locale.US,
                "%s+ %s (%d h, %.0f%% off) $%.2f%n", indent, name, hours(), discountPercent, price()));
        for (CourseItem item : items) {
            sb.append(item.outline(indent + "    "));
        }
        return sb.toString();
    }
}
