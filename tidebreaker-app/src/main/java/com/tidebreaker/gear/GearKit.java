package com.tidebreaker.gear;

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

    public Wetsuit wetsuit() {
        return wetsuit;
    }

    public Leash leash() {
        return leash;
    }
}
