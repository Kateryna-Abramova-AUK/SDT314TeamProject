package com.tidebreaker.gear;


/**
 * Design pattern: Abstract Factory.
 * Purpose: Leash creates wetsuit-and-leash families that match the customer skill level.
 * Usage: Choose a concrete GearFactory and consume GearKit without constructing incompatible gear.
 */
public interface Leash { String describe(); }
