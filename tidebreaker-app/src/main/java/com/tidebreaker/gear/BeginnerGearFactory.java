package com.tidebreaker.gear;

public final class BeginnerGearFactory implements GearFactory {
    @Override
    public Wetsuit createWetsuit() {
        return new PaddedWetsuit();
    }

    @Override
    public Leash createLeash() {
        return new CoiledLeash();
    }

    private static final class PaddedWetsuit implements Wetsuit {
        public String describe() {
            return "4/3 mm full suit with extra padding";
        }
    }

    private static final class CoiledLeash implements Leash {
        public String describe() {
            return "9 ft coiled ankle leash (stays out of the way)";
        }
    }
}
