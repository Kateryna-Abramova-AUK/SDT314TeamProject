package com.tidebreaker.inventory;

import com.tidebreaker.gear.SkillLevel;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Single source of truth for the school's individually tracked boards.
 */

/**
 * Design pattern: Singleton and Flyweight.
 * Purpose: EquipmentInventory shares one equipment inventory and reuses immutable BoardModel specifications.
 * Usage: Register boards once and keep only board IDs and status outside the shared model.
 */
public final class EquipmentInventory {
    private static volatile EquipmentInventory instance;
    private final Map<String, Board> boards = new LinkedHashMap<>();

    private static final class Board {
        final BoardModel model;
        EquipmentStatus status = EquipmentStatus.AVAILABLE;
        Checkout checkout;

        Board(BoardModel model) { this.model = model; }
    }

    /** A return must present the credential issued for this particular checkout. */
    public static final class Checkout {
        private final String boardId;

        private Checkout(String boardId) { this.boardId = boardId; }

        public String boardId() { return boardId; }
    }

    EquipmentInventory() { }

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
        if (boardId == null || boardId.isBlank()) {
            throw new IllegalArgumentException("Board ID is required");
        }
        boards.putIfAbsent(boardId, new Board(Objects.requireNonNull(model, "Board model is required")));
    }

    public synchronized Checkout checkOut(String equipmentId) {
        Board board = boards.get(equipmentId);
        if (board == null || board.status != EquipmentStatus.AVAILABLE) {
            return null;
        }
        board.status = EquipmentStatus.RENTED;
        board.checkout = new Checkout(equipmentId);
        return board.checkout;
    }

    /** Finds the first available board suited to the level. */
    public synchronized String availableBoardFor(SkillLevel level) {
        for (Map.Entry<String, Board> board : boards.entrySet()) {
            if (board.getValue().model.level() == level && board.getValue().status == EquipmentStatus.AVAILABLE) {
                return board.getKey();
            }
        }
        return null;
    }

    public synchronized boolean checkIn(Checkout checkout, boolean conditionOk) {
        if (checkout == null) {
            return false;
        }
        Board board = boards.get(checkout.boardId());
        if (board == null || board.checkout != checkout) {
            return false;
        }
        board.checkout = null;
        board.status = conditionOk ? EquipmentStatus.AVAILABLE : EquipmentStatus.NEEDS_REPAIR;
        return true;
    }

    public synchronized EquipmentStatus statusOf(String equipmentId) {
        Board board = boards.get(equipmentId);
        return board == null ? null : board.status;
    }

    public boolean isAvailable(String equipmentId) {
        return statusOf(equipmentId) == EquipmentStatus.AVAILABLE;
    }

    public synchronized String describeBoard(String boardId) {
        Board board = boards.get(boardId);
        return board == null ? boardId : board.model.describe(boardId);
    }

    public synchronized int boardCount() { return boards.size(); }
}
