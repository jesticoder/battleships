package com.battleships.model;

/** Rendering state of a single grid cell. */
public enum CellState {
    EMPTY,
    SHIP,
    MISS,
    HIT,
    SUNK
}
