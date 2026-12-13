package com.tidebreaker.gear;

/** Supplies matching wetsuits and leashes. The rental desk assigns a specific board from inventory. */
public interface GearFactory {
    Wetsuit createWetsuit();
    Leash createLeash();
}
