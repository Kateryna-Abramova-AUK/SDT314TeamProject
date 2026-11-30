package com.tidebreaker.gear;

public enum SkillLevel {
    BEGINNER, ADVANCED;

    public GearFactory gearFactory() {
        return switch (this) {
            case BEGINNER -> new BeginnerGearFactory();
            case ADVANCED -> new AdvancedGearFactory();
        };
    }
}
