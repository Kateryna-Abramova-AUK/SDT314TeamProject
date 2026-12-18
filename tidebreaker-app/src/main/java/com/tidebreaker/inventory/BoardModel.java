package com.tidebreaker.inventory;

import java.util.Locale;

import com.tidebreaker.gear.SkillLevel;

public final class BoardModel {
    private final String name;
    private final double lengthFt;
    private final int volumeLiters;
    private final String construction;
    private final SkillLevel level;

    BoardModel(String name, double lengthFt, int volumeLiters, String construction, SkillLevel level) {
        this.name = name;
        this.lengthFt = lengthFt;
        this.volumeLiters = volumeLiters;
        this.construction = construction;
        this.level = level;
    }

    public SkillLevel level() {
        return level;
    }

    boolean hasSpec(double lengthFt, int volumeLiters, String construction, SkillLevel level) {
        return this.lengthFt == lengthFt && this.volumeLiters == volumeLiters
                && this.construction.equals(construction) && this.level == level;
    }

    public String describe(String boardId) {
        return String.format(Locale.US, "%s %s (%.1f ft, %d L, %s)",
                boardId, name, lengthFt, volumeLiters, construction);
    }
}
