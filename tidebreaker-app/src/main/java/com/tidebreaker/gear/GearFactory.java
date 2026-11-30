package com.tidebreaker.gear;

// Previous approach: the factory also created a SurfBoard (a fixed text such as
//   "9 ft foam soft-top longboard") that was written on the rental order.
// Issue: the physical board is chosen separately from the fleet (EquipmentInventory/BoardModel),
//   so the order could say "9 ft longboard" while the customer was handed an 8 ft Foam Funboard.
// Fix: boards come only from the fleet; the gear family is now the wetsuit and leash that must match.
public interface GearFactory {
    Wetsuit createWetsuit();
    Leash createLeash();
}
