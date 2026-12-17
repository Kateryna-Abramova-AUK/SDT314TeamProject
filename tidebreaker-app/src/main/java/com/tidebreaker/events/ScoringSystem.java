package com.tidebreaker.events;


/**
 * Design pattern: Abstract Factory and Builder.
 * Purpose: ScoringSystem groups event registration and scoring components and assembles validated competitions.
 * Usage: Use EventKitFactory for a compatible event family and CompetitionEvent.Builder for optional fields.
 */
public interface ScoringSystem { void record(String participant, double value); }
