package com.tidebreaker.catalog;

/** Anything the school sells as a course: a single lesson, a whole program, or either with extras. */

/**
 * Design pattern: Composite and Decorator.
 * Purpose: CourseItem treats lessons, bundles, and stackable course extras through the CourseItem contract.
 * Usage: Compose bundles and add extras at runtime without changing course classes.
 */
public interface CourseItem {
    String name();
    double price();
    int hours();

    /** Multi-line breakdown, indented by depth. */
    String outline(String indent);
}
