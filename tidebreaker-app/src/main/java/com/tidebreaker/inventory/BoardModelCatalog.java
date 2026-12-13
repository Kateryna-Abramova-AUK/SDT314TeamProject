package com.tidebreaker.inventory;

import com.tidebreaker.gear.SkillLevel;
import java.util.HashMap;
import java.util.Map;

/** Maintains one consistent specification per board model name. */
public final class BoardModelCatalog {
    private static final Map<String, BoardModel> MODELS = new HashMap<>();

    private BoardModelCatalog() { }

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
