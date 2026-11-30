package com.tidebreaker.lessons;

import java.util.HashMap;
import java.util.Map;

/** Keeps master lesson plans and hands out independent copies */
public final class LessonPlanRegistry {
    private final Map<String, LessonPlan> templates = new HashMap<>();

    public void register(String key, LessonPlan template) {
        templates.put(key, template.copy());
    }

    public LessonPlan create(String key) {
        LessonPlan template = templates.get(key);
        if (template == null) {
            throw new IllegalArgumentException("No lesson template named " + key);
        }
        return template.copy();
    }
}
