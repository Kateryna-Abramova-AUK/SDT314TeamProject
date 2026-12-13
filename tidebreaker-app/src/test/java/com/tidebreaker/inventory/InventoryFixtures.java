package com.tidebreaker.inventory;

import com.tidebreaker.gear.SkillLevel;

public final class InventoryFixtures {
    private InventoryFixtures() { }

    public static EquipmentInventory emptyInventory() {
        return new EquipmentInventory();
    }

    public static BoardModel boardModel(SkillLevel level) {
        return new BoardModel("School board", 8, 65, "foam", level);
    }
}
