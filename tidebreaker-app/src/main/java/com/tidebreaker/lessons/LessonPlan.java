package com.tidebreaker.lessons;

import java.util.ArrayList;
import java.util.List;

/** A lesson plan that is copied from a master template */

/**
 * Design pattern: Prototype.
 * Purpose: LessonPlan creates independent lesson-plan copies from approved templates.
 * Usage: Register one master plan and create a fresh copy for each session.
 */
public final class LessonPlan implements Copyable<LessonPlan> {
    private String title;
    private final String skillLevel;
    private final int sessions;
    private String instructor = "unassigned";
    private final List<String> drills = new ArrayList<>();
    private final List<String> safetyChecks = new ArrayList<>();

    public LessonPlan(String title, String skillLevel, int sessions) {
        this.title = title;
        this.skillLevel = skillLevel;
        this.sessions = sessions;
    }

    private LessonPlan(LessonPlan source) {
        this.title = source.title;
        this.skillLevel = source.skillLevel;
        this.sessions = source.sessions;
        this.instructor = source.instructor;
        this.drills.addAll(source.drills);
        this.safetyChecks.addAll(source.safetyChecks);
    }

    @Override public LessonPlan copy() { return new LessonPlan(this); }

    public LessonPlan title(String title)           { this.title = title; return this; }
    public LessonPlan instructor(String instructor) { this.instructor = instructor; return this; }
    public LessonPlan addDrill(String drill)        { this.drills.add(drill); return this; }
    public LessonPlan addSafetyCheck(String check)  { this.safetyChecks.add(check); return this; }

    public String instructor() { return instructor; }

    @Override public String toString() {
        return title + " (" + skillLevel + ", " + sessions + " sessions, instructor: " + instructor + ")\n"
                + "  drills: " + drills + "\n"
                + "  safety checks: " + safetyChecks;
    }
}
