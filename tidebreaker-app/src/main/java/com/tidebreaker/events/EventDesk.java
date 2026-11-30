package com.tidebreaker.events;

/** Runs any kind of event */
public final class EventDesk {
    private EventDesk() { }

    public static void run(String title, EventKitFactory kit, String[] people, double[] values) {
        if (people.length != values.length) {
            throw new IllegalArgumentException("Each participant needs exactly one value");
        }
        RegistrationForm form = kit.createRegistrationForm();
        ScoringSystem scoring = kit.createScoringSystem();
        ResultsBoard board = kit.createResultsBoard();

        System.out.println("=== " + title + " ===");
        for (int i = 0; i < people.length; i++) {
            form.register(people[i]);
            scoring.record(people[i], values[i]);
        }
        board.publish();
    }
}
