package com.battleships.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A player's own 10x10 board: ship placement (with the "no touching, not even
 * diagonally" rule) and incoming-shot resolution.
 */
public final class Board {

    private final int size = Coordinate.SIZE;
    private final Ship[][] occupancy = new Ship[size][size];
    private final boolean[][] shotAt = new boolean[size][size];
    private final List<Ship> ships = new ArrayList<>();

    /** Whether the given ship (as a list of cells) could legally be placed right now. */
    public boolean canPlace(List<Coordinate> cells) {
        for (Coordinate c : cells) {
            if (occupancy[c.row()][c.col()] != null) {
                return false;
            }
            for (int dr = -1; dr <= 1; dr++) {
                for (int dc = -1; dc <= 1; dc++) {
                    int nr = c.row() + dr;
                    int nc = c.col() + dc;
                    if (Coordinate.isInBounds(nr, nc) && occupancy[nr][nc] != null) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    public static List<Coordinate> cellsFor(ShipType type, Coordinate anchor, Orientation orientation) {
        List<Coordinate> cells = new ArrayList<>(type.size());
        for (int i = 0; i < type.size(); i++) {
            int row = anchor.row() + (orientation == Orientation.VERTICAL ? i : 0);
            int col = anchor.col() + (orientation == Orientation.HORIZONTAL ? i : 0);
            if (!Coordinate.isInBounds(row, col)) {
                return null;
            }
            cells.add(new Coordinate(row, col));
        }
        return cells;
    }

    /** Attempts to place a ship anchored at its first cell. Returns true on success. */
    public boolean place(ShipType type, Coordinate anchor, Orientation orientation) {
        if (remainingCount(type) <= 0) {
            return false;
        }
        List<Coordinate> cells = cellsFor(type, anchor, orientation);
        if (cells == null || !canPlace(cells)) {
            return false;
        }
        Ship ship = new Ship(type, cells);
        for (Coordinate c : cells) {
            occupancy[c.row()][c.col()] = ship;
        }
        ships.add(ship);
        return true;
    }

    public int remainingCount(ShipType type) {
        long placed = ships.stream().filter(s -> s.type() == type).count();
        return type.count() - (int) placed;
    }

    public boolean isFleetComplete() {
        for (ShipType type : ShipType.values()) {
            if (remainingCount(type) > 0) {
                return false;
            }
        }
        return true;
    }

    public void clear() {
        for (Ship[] row : occupancy) {
            java.util.Arrays.fill(row, null);
        }
        for (boolean[] row : shotAt) {
            java.util.Arrays.fill(row, false);
        }
        ships.clear();
    }

    /** Randomly places the entire remaining fleet, retrying until every ship fits legally. */
    public void randomizeFleet() {
        clear();
        Random random = new Random();
        for (ShipType type : ShipType.values()) {
            for (int i = 0; i < type.count(); i++) {
                boolean placed = false;
                while (!placed) {
                    int row = random.nextInt(size);
                    int col = random.nextInt(size);
                    Orientation orientation = random.nextBoolean() ? Orientation.HORIZONTAL : Orientation.VERTICAL;
                    placed = place(type, new Coordinate(row, col), orientation);
                }
            }
        }
    }

    public ShotOutcome receiveShot(Coordinate c) {
        if (shotAt[c.row()][c.col()]) {
            return ShotOutcome.alreadyShot();
        }
        shotAt[c.row()][c.col()] = true;
        Ship ship = occupancy[c.row()][c.col()];
        if (ship == null) {
            return ShotOutcome.miss();
        }
        ship.registerHit(c);
        if (ship.isSunk()) {
            return ShotOutcome.sunk(ship.type(), allSunk());
        }
        return ShotOutcome.hit();
    }

    public boolean allSunk() {
        return !ships.isEmpty() && ships.stream().allMatch(Ship::isSunk);
    }

    public CellState stateAt(Coordinate c) {
        Ship ship = occupancy[c.row()][c.col()];
        boolean shot = shotAt[c.row()][c.col()];
        if (ship == null) {
            return shot ? CellState.MISS : CellState.EMPTY;
        }
        if (!shot) {
            return CellState.SHIP;
        }
        return ship.isSunk() ? CellState.SUNK : CellState.HIT;
    }

    public List<Ship> ships() {
        return List.copyOf(ships);
    }

    public int size() {
        return size;
    }
}
