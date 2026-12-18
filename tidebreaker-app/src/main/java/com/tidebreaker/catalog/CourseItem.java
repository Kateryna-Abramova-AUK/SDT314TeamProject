package com.tidebreaker.catalog;

public interface CourseItem {
    String name();

    double price();

    int hours();

    String outline(String indent);
}
