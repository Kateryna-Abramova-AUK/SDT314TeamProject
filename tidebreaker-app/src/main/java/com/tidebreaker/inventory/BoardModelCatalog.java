package com.tidebreaker.inventory;

import com.tidebreaker.gear.SkillLevel;
import java.util.HashMap;
import java.util.Map;

/** Hands out one shared BoardModel per model name instead of a new object per board. */
public final class BoardModelCatalog {
    private static final Map<String, BoardModel> MODELS = new HashMap<>();

    private BoardModelCatalog() { }

    // Previous approach: computeIfAbsent(name, ...) returned the stored model for a name.
    // Issue: a request with the same name but a different spec (e.g. 10.0 ft instead of 9.0 ft)
    //   silently got the old model, so a typo or a changed spec went unnoticed.
    // Fix: reuse the stored model only if its spec matches; otherwise reject the request.
    public static synchronized BoardModel model(String name, double lengthFt, int volumeLiters,
                                                String construction, SkillLevel level) {
        BoardModel existing = MODELS.get(name);
        if (existing == null) {
            BoardModel created = new BoardModel(name, lengthFt, volumeLiters, construction, level);
            MODELS.put(name, created);
            return created;
        }
        if (!existing.hasSpec(lengthFt, volumeLiters, construction, level)) {
            throw new IllegalArgumentException("Board model '" + name
                    + "' already exists with a different spec: " + existing.describe("existing"));
        }
        return existing;
    }

    public static synchronized int modelCount() { return MODELS.size(); }
}
