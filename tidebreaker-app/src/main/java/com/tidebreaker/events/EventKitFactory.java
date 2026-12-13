package com.tidebreaker.events;

public interface EventKitFactory {
    /** Lets a factory provide fresh state before its products are created for an event. */
    default EventKitFactory forEvent() { return this; }

    RegistrationForm createRegistrationForm();
    ScoringSystem createScoringSystem();
    ResultsBoard createResultsBoard();
}
