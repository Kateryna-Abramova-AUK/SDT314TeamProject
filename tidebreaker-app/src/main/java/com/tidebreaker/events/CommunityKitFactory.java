package com.tidebreaker.events;

import java.util.Map;
import java.util.TreeMap;


/**
 * Design pattern: Abstract Factory and Builder.
 * Purpose: CommunityKitFactory groups event registration and scoring components and assembles validated competitions.
 * Usage: Use EventKitFactory for a compatible event family and CompetitionEvent.Builder for optional fields.
 */
public final class CommunityKitFactory implements EventKitFactory {
    private final Map<String, Double> hours = new TreeMap<>();

    @Override public RegistrationForm createRegistrationForm() { return new SignUpSheet(); }
    @Override public ScoringSystem createScoringSystem()       { return new ParticipationLog(hours); }
    @Override public ResultsBoard createResultsBoard()         { return new ThankYouBoard(hours); }

    private static final class SignUpSheet implements RegistrationForm {
        public void register(String participant) {
            System.out.println("[Community] " + participant + " signed up: name only, no waiver needed");
        }
    }

    private static final class ParticipationLog implements ScoringSystem {
        private final Map<String, Double> hours;
        ParticipationLog(Map<String, Double> hours) { this.hours = hours; }
        public void record(String participant, double volunteerHours) {
            hours.merge(participant, volunteerHours, Double::sum);
        }
    }

    private static final class ThankYouBoard implements ResultsBoard {
        private final Map<String, Double> hours;
        ThankYouBoard(Map<String, Double> hours) { this.hours = hours; }
        public void publish() {
            System.out.println("[Community] Thank-you board (no ranking):");
            hours.forEach((name, volunteerHours) ->
                    System.out.println("  " + name + " - " + volunteerHours + " volunteer hours"));
        }
    }
}
