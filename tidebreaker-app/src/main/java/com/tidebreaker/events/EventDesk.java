package com.tidebreaker.events;

/** Runs any kind of event */

/**
 * Design pattern: Abstract Factory and Builder.
 * Purpose: EventDesk groups event registration and scoring components and assembles validated competitions.
 * Usage: Use EventKitFactory for a compatible event family and CompetitionEvent.Builder for optional fields.
 */
public final class EventDesk {
    private EventDesk() { }

    public static void run(String title, EventKitFactory kit, String[] people, double[] values) {
        if (people.length != values.length) {
            throw new IllegalArgumentException("Each participant needs exactly one value");
        }
        EventKitFactory eventKit = kit.forEvent();
        RegistrationForm form = eventKit.createRegistrationForm();
        ScoringSystem scoring = eventKit.createScoringSystem();
        ResultsBoard board = eventKit.createResultsBoard();

        System.out.println("=== " + title + " ===");
        for (int i = 0; i < people.length; i++) {
            form.register(people[i]);
            scoring.record(people[i], values[i]);
        }
        board.publish();
    }
}
