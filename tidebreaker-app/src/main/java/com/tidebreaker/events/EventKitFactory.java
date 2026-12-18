package com.tidebreaker.events;

public interface EventKitFactory {
    default EventKitFactory forEvent() {
        return this;
    }

    RegistrationForm createRegistrationForm();

    ScoringSystem createScoringSystem();

    ResultsBoard createResultsBoard();
}
