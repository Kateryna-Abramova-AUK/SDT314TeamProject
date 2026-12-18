package com.tidebreaker.events;

public interface ScoringSystem {
    void record(String participant, double value);
}
