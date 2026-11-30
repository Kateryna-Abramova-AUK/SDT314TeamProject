package com.tidebreaker.catalog;

/** Anything the school sells as a course: a single lesson, a whole program, or either with extras. */
public interface CourseItem {
    String name();
    double price();
    int hours();

    /** Multi-line breakdown, indented by depth. */
    String outline(String indent);
}
