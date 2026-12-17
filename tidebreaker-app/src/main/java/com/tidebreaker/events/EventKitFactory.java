package com.tidebreaker.events;


/**
 * Design pattern: Abstract Factory and Builder.
 * Purpose: EventKitFactory groups event registration and scoring components and assembles validated competitions.
 * Usage: Use EventKitFactory for a compatible event family and CompetitionEvent.Builder for optional fields.
 */
public interface EventKitFactory {
    /** Lets a factory provide fresh state before its products are created for an event. */
    default EventKitFactory forEvent() { return this; }

    RegistrationForm createRegistrationForm();
    ScoringSystem createScoringSystem();
    ResultsBoard createResultsBoard();
}
