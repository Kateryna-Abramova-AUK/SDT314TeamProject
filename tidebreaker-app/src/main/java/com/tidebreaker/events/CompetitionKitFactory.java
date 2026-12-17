package com.tidebreaker.events;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;


/**
 * Design pattern: Abstract Factory and Builder.
 * Purpose: CompetitionKitFactory groups event registration and scoring components and assembles validated competitions.
 * Usage: Use EventKitFactory for a compatible event family and CompetitionEvent.Builder for optional fields.
 */
public final class CompetitionKitFactory implements EventKitFactory {
    private final Map<String, Double> scores = new HashMap<>();   // shared by scoring + board

    @Override public CompetitionKitFactory forEvent()          { return new CompetitionKitFactory(); }
    @Override public RegistrationForm createRegistrationForm() { return new CompetitorRegistration(); }
    @Override public ScoringSystem createScoringSystem()       { return new HeatScoring(scores); }
    @Override public ResultsBoard createResultsBoard()         { return new LiveLeaderboard(scores); }

    public Map<String, Double> standings() {
        return sortedScores(scores);
    }

    private static Map<String, Double> sortedScores(Map<String, Double> scores) {
        Map<String, Double> sorted = new LinkedHashMap<>();
        scores.entrySet().stream().sorted(Map.Entry.<String, Double>comparingByValue().reversed()
                .thenComparing(Map.Entry.comparingByKey()))
                .forEach(entry -> sorted.put(entry.getKey(), entry.getValue()));
        return sorted;
    }

    private static final class CompetitorRegistration implements RegistrationForm {
        public void register(String participant) {
            System.out.println("[Competition] " + participant + " registered: division chosen, waiver signed");
        }
    }

    private static final class HeatScoring implements ScoringSystem {
        private final Map<String, Double> scores;
        HeatScoring(Map<String, Double> scores) { this.scores = scores; }
        public void record(String participant, double value) {
            if (!Double.isFinite(value) || value < 0 || value > 10) {
                throw new IllegalArgumentException("Judge score must be between 0 and 10");
            }
            scores.merge(participant, value, Math::max);       // best ride counts
        }
    }

    private static final class LiveLeaderboard implements ResultsBoard {
        private final Map<String, Double> scores;
        LiveLeaderboard(Map<String, Double> scores) { this.scores = scores; }
        public void publish() {
            System.out.println("[Competition] Live leaderboard:");
            sortedScores(scores).forEach((name, score) -> System.out.println("  " + name + " - " + score + " pts"));
        }
    }
}
