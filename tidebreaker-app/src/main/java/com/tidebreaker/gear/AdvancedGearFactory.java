package com.tidebreaker.gear;

public final class AdvancedGearFactory implements GearFactory {
    @Override
    public Wetsuit createWetsuit() {
        return new FlexWetsuit();
    }

    @Override
    public Leash createLeash() {
        return new StraightLeash();
    }

    private static final class FlexWetsuit implements Wetsuit {
        public String describe() {
            return "3/2 mm stretch full suit";
        }
    }

    private static final class StraightLeash implements Leash {
        public String describe() {
            return "6 ft straight performance leash";
        }
    }
}
