package com.tidebreaker.inventory;

import com.tidebreaker.gear.SkillLevel;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Single source of truth for every board and wetsuit the school owns.
 */
public final class EquipmentInventory {
    private static volatile EquipmentInventory instance;
    private final Map<String, EquipmentStatus> stock = new LinkedHashMap<>();
    private final Map<String, BoardModel> boards = new LinkedHashMap<>();

    private EquipmentInventory() { }

    public static EquipmentInventory getInstance() {
        if (instance == null) {
            synchronized (EquipmentInventory.class) {
                if (instance == null) {
                    instance = new EquipmentInventory();
                }
            }
        }
        return instance;
    }

    public synchronized void registerBoard(String boardId, BoardModel model) {
        boards.put(boardId, model);
        stock.put(boardId, EquipmentStatus.AVAILABLE);
    }

    public synchronized boolean checkOut(String equipmentId) {
        if (stock.get(equipmentId) == EquipmentStatus.AVAILABLE) {
            stock.put(equipmentId, EquipmentStatus.RENTED);
            return true;
        }
        return false;
    }

    /** Checks out the first available board suited to the level, or returns null if none is free. */
    public synchronized String checkOutBoardFor(SkillLevel level) {
        for (Map.Entry<String, BoardModel> board : boards.entrySet()) {
            if (board.getValue().level() == level && checkOut(board.getKey())) {
                return board.getKey();
            }
        }
        return null;
    }

    public synchronized void checkIn(String equipmentId, boolean conditionOk) {
        stock.put(equipmentId, conditionOk ? EquipmentStatus.AVAILABLE : EquipmentStatus.NEEDS_REPAIR);
    }

    public synchronized EquipmentStatus statusOf(String equipmentId) {
        return stock.get(equipmentId);
    }

    public boolean isAvailable(String equipmentId) {
        return statusOf(equipmentId) == EquipmentStatus.AVAILABLE;
    }

    public synchronized String describeBoard(String boardId) {
        BoardModel model = boards.get(boardId);
        return model == null ? boardId : model.describe(boardId);
    }

    public synchronized int boardCount() { return boards.size(); }
}
