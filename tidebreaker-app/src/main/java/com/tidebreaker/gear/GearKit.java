package com.tidebreaker.gear;


/**
 * Design pattern: Abstract Factory.
 * Purpose: GearKit creates wetsuit-and-leash families that match the customer skill level.
 * Usage: Choose a concrete GearFactory and consume GearKit without constructing incompatible gear.
 */
public final class GearKit {
    private final Wetsuit wetsuit;
    private final Leash leash;

    public GearKit(GearFactory factory) {
        this.wetsuit = factory.createWetsuit();
        this.leash = factory.createLeash();
    }

    public static GearKit forLevel(SkillLevel level) {
        return new GearKit(level.gearFactory());
    }

    public Wetsuit wetsuit()  { return wetsuit; }
    public Leash leash()      { return leash; }
}
