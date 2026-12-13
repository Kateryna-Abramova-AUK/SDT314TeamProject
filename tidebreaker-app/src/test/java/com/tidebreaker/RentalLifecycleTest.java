package com.tidebreaker;

import com.tidebreaker.gear.SkillLevel;
import com.tidebreaker.inventory.BoardModel;
import com.tidebreaker.inventory.EquipmentInventory;
import com.tidebreaker.inventory.EquipmentStatus;
import com.tidebreaker.inventory.InventoryFixtures;
import com.tidebreaker.rental.BoardRental;
import com.tidebreaker.rental.OffPeakRentalPricing;
import com.tidebreaker.rental.PricingTier;
import com.tidebreaker.rental.RentalOrderBuilder;
import com.tidebreaker.rental.RentalPackages;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RentalLifecycleTest {
    @Test
    void validatesAndPricesOptionalItemsBeforeCheckingOutABoard() {
        EquipmentInventory inventory = InventoryFixtures.emptyInventory();
        String boardId = "test-walk-in";
        BoardModel model = InventoryFixtures.boardModel(SkillLevel.BEGINNER);
        inventory.registerBoard(boardId, model);

        assertThrows(IllegalArgumentException.class, () -> new RentalOrderBuilder(" ", PricingTier.DAILY));
        assertThrows(IllegalArgumentException.class, () -> new RentalOrderBuilder("Alex", null));
        assertThrows(IllegalStateException.class, () -> dailyOrder().addInsurance().build());
        assertThrows(IllegalStateException.class, () -> dailyOrder().addWetsuit(" ").build());
        assertThrows(IllegalStateException.class, () -> dailyOrder().addWetsuit("Medium").addRoofRack().build());
        assertEquals(60, dailyOrder().addWetsuit("Medium").build().total());
        assertThrows(IllegalStateException.class, () -> RentalPackages.rentBoard(inventory, boardId,
                dailyOrder().withPricingStrategy(base -> Double.NaN)));
        assertThrows(IllegalStateException.class, () -> RentalPackages.rentBoard(inventory, boardId,
                dailyOrder().withPricingStrategy(base -> -1)));
        assertTrue(inventory.isAvailable(boardId));
        assertThrows(IllegalStateException.class, () -> RentalPackages.rentBoard(inventory, "unknown-board", dailyOrder()));
        assertNull(inventory.statusOf("unknown-board"));
        assertFalse(inventory.checkIn(null, true));

        BoardRental first = RentalPackages.rentBoard(inventory, boardId, dailyOrder().addInsurance()
                .withPricingStrategy(new OffPeakRentalPricing(PricingTier.DAILY)));
        assertEquals(133.20, first.order().total(), 0.001);
        assertEquals(inventory.describeBoard(boardId), first.order().board());
        inventory.registerBoard(boardId, model);
        assertEquals(EquipmentStatus.RENTED, inventory.statusOf(boardId));
        assertThrows(IllegalStateException.class, () -> RentalPackages.rentBoard(inventory, boardId, dailyOrder()));
        assertTrue(first.returnBoard(true));
        assertTrue(inventory.isAvailable(boardId));

        BoardRental second = RentalPackages.rentBoard(inventory, boardId, dailyOrder());
        assertEquals(100, second.order().total());
        assertFalse(first.returnBoard(false));
        assertEquals(EquipmentStatus.RENTED, inventory.statusOf(boardId));
        assertTrue(second.returnBoard(false));
        assertFalse(second.returnBoard(true));
        inventory.registerBoard(boardId, model);
        assertEquals(EquipmentStatus.NEEDS_REPAIR, inventory.statusOf(boardId));
        assertThrows(IllegalStateException.class, () -> RentalPackages.rentBoard(inventory, boardId, dailyOrder()));
    }

    @Test
    void checkoutRejectsAnUnknownBoardAndReturnsStayWithTheIssuingInventory() {
        EquipmentInventory firstInventory = InventoryFixtures.emptyInventory();
        EquipmentInventory secondInventory = InventoryFixtures.emptyInventory();
        String boardId = "board-01";
        assertNull(firstInventory.checkOut(boardId));
        assertEquals(0, firstInventory.boardCount());

        BoardModel model = InventoryFixtures.boardModel(SkillLevel.BEGINNER);
        firstInventory.registerBoard(boardId, model);
        secondInventory.registerBoard(boardId, model);
        EquipmentInventory.Checkout firstCheckout = firstInventory.checkOut(boardId);
        EquipmentInventory.Checkout secondCheckout = secondInventory.checkOut(boardId);
        assertNotNull(firstCheckout);
        assertNotNull(secondCheckout);
        assertNull(firstInventory.checkOut(boardId));
        assertFalse(secondInventory.checkIn(firstCheckout, true));
        assertEquals(EquipmentStatus.RENTED, secondInventory.statusOf(boardId));
        assertTrue(firstInventory.checkIn(firstCheckout, true));
        assertTrue(firstInventory.isAvailable(boardId));
        assertTrue(secondInventory.checkIn(secondCheckout, false));
        assertEquals(EquipmentStatus.NEEDS_REPAIR, secondInventory.statusOf(boardId));
        assertNull(secondInventory.checkOut(boardId));
    }

    private RentalOrderBuilder dailyOrder() {
        return new RentalOrderBuilder("Alex", PricingTier.DAILY);
    }
}
