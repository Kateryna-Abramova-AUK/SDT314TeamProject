package com.tidebreaker.events;

public interface EventKitFactory {
    RegistrationForm createRegistrationForm();
    ScoringSystem createScoringSystem();
    ResultsBoard createResultsBoard();
}
