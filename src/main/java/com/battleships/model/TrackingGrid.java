package com.battleships.model;

/**
 * Tracks what a player knows about the *opponent's* board: which cells have
 * been fired at and the result. Used to render "Enemy Waters" and to prevent
 * firing at the same cell twice.
 */
public final class TrackingGrid {

    private final int size = Coordinate.SIZE;
    private final CellState[][] state = new CellState[size][size];

    public TrackingGrid() {
        for (CellState[] row : state) {
            java.util.Arrays.fill(row, CellState.EMPTY);
        }
    }

    public boolean alreadyShot(Coordinate c) {
        return state[c.row()][c.col()] != CellState.EMPTY;
    }

    public void mark(Coordinate c, CellState newState) {
        state[c.row()][c.col()] = newState;
    }

    public CellState stateAt(Coordinate c) {
        return state[c.row()][c.col()];
    }

    public int size() {
        return size;
    }
}
