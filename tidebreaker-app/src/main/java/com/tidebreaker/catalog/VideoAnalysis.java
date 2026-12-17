package com.tidebreaker.catalog;


/**
 * Design pattern: Composite and Decorator.
 * Purpose: VideoAnalysis treats lessons, bundles, and stackable course extras through the CourseItem contract.
 * Usage: Compose bundles and add extras at runtime without changing course classes.
 */
public final class VideoAnalysis extends CourseExtra {
    public VideoAnalysis(CourseItem course) { super(course); }

    @Override protected String extraName()  { return "video analysis"; }
    @Override protected double extraPrice() { return 40; }
}
