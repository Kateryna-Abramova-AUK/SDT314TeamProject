package com.tidebreaker.inventory;


/**
 * Design pattern: Singleton and Flyweight.
 * Purpose: EquipmentStatus shares one equipment inventory and reuses immutable BoardModel specifications.
 * Usage: Register boards once and keep only board IDs and status outside the shared model.
 */
public enum EquipmentStatus { AVAILABLE, RENTED, NEEDS_REPAIR }
