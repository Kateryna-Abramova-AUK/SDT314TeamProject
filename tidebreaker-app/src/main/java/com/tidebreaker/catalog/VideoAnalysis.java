package com.tidebreaker.catalog;

public final class VideoAnalysis extends CourseExtra {
    public VideoAnalysis(CourseItem course) {
        super(course);
    }

    @Override
    protected String extraName() {
        return "video analysis";
    }

    @Override
    protected double extraPrice() {
        return 40;
    }
}
