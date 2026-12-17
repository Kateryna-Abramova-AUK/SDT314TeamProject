package com.tidebreaker.gear;


/**
 * Design pattern: Abstract Factory.
 * Purpose: AdvancedGearFactory creates wetsuit-and-leash families that match the customer skill level.
 * Usage: Choose a concrete GearFactory and consume GearKit without constructing incompatible gear.
 */
public final class AdvancedGearFactory implements GearFactory {
    @Override public Wetsuit createWetsuit()   { return new FlexWetsuit(); }
    @Override public Leash createLeash()       { return new StraightLeash(); }

    private static final class FlexWetsuit implements Wetsuit {
        public String describe() { return "3/2 mm stretch full suit"; }
    }
    private static final class StraightLeash implements Leash {
        public String describe() { return "6 ft straight performance leash"; }
    }
}
