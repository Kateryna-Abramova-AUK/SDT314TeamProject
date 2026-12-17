package com.tidebreaker.rental;

import com.tidebreaker.gear.GearKit;
import com.tidebreaker.gear.SkillLevel;
import com.tidebreaker.inventory.EquipmentInventory;


/**
 * Design pattern: Builder and Facade.
 * Purpose: RentalPackages provides convenient rental package assembly behind the low-level builder.
 * Usage: Use it for standard lesson-kit and board-rental combinations.
 */
public final class RentalPackages {
    private RentalPackages() { }

    public static RentalOrderBuilder fromKit(String customer, PricingTier tier, GearKit kit, String board) {
        RentalOrderBuilder order = new RentalOrderBuilder(customer, tier)
                .addWetsuit(kit.wetsuit().describe())
                .addLeash(kit.leash().describe());
        return board == null ? order : order.addBoard(board);
    }

    public static BoardRental rentBoard(String boardId, RentalOrderBuilder builder) {
        return rentBoard(EquipmentInventory.getInstance(), boardId, builder);
    }

    public static BoardRental rentBoard(EquipmentInventory inventory, String boardId, RentalOrderBuilder builder) {
        if (boardId == null || boardId.isBlank()) {
            throw new IllegalArgumentException("Board ID is required");
        }
        RentalOrder order = builder.addBoard(inventory.describeBoard(boardId)).build();
        EquipmentInventory.Checkout checkout = inventory.checkOut(boardId);
        if (checkout == null) {
            throw new IllegalStateException("Board is unavailable: " + boardId);
        }
        return new BoardRental(order, checkout, inventory);
    }

    public static BoardRental rentLessonKit(String customer, SkillLevel level) {
        return rentLessonKit(EquipmentInventory.getInstance(), customer, level);
    }

    /** Selects and rents a suitable board in one inventory operation. */
    public static BoardRental rentLessonKit(EquipmentInventory inventory, String customer, SkillLevel level) {
        RentalOrderBuilder builder = fromKit(customer, PricingTier.HOURLY, GearKit.forLevel(level), null)
                .addInsurance();
        synchronized (inventory) {
            String boardId = inventory.availableBoardFor(level);
            return boardId == null ? null : rentBoard(inventory, boardId, builder);
        }
    }
}
