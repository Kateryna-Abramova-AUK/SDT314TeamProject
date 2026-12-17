package com.tidebreaker.gear;

/** Supplies matching wetsuits and leashes. The rental desk assigns a specific board from inventory. */

/**
 * Design pattern: Abstract Factory.
 * Purpose: GearFactory creates wetsuit-and-leash families that match the customer skill level.
 * Usage: Choose a concrete GearFactory and consume GearKit without constructing incompatible gear.
 */
public interface GearFactory {
    Wetsuit createWetsuit();
    Leash createLeash();
}
