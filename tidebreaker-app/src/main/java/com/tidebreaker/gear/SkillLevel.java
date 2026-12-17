package com.tidebreaker.gear;


/**
 * Design pattern: Abstract Factory.
 * Purpose: SkillLevel creates wetsuit-and-leash families that match the customer skill level.
 * Usage: Choose a concrete GearFactory and consume GearKit without constructing incompatible gear.
 */
public enum SkillLevel {
    BEGINNER, ADVANCED;

    public GearFactory gearFactory() {
        return switch (this) {
            case BEGINNER -> new BeginnerGearFactory();
            case ADVANCED -> new AdvancedGearFactory();
        };
    }
}
