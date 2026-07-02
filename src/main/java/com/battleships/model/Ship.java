package com.battleships.model;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class Ship {

    private final ShipType type;
    private final List<Coordinate> cells;
    private final Set<Coordinate> hits = new HashSet<>();

    public Ship(ShipType type, List<Coordinate> cells) {
        if (cells.size() != type.size()) {
            throw new IllegalArgumentException(
                    "Ship " + type + " needs " + type.size() + " cells, got " + cells.size());
        }
        this.type = type;
        this.cells = List.copyOf(cells);
    }

    public ShipType type() {
        return type;
    }

    public List<Coordinate> cells() {
        return cells;
    }

    public boolean occupies(Coordinate c) {
        return cells.contains(c);
    }

    /** Returns true if this cell belongs to the ship and was not already hit. */
    public boolean registerHit(Coordinate c) {
        if (!occupies(c)) {
            return false;
        }
        return hits.add(c);
    }

    public boolean isSunk() {
        return hits.size() == cells.size();
    }
}
