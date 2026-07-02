package com.battleships.model;

public record ShotOutcome(Type type, ShipType sunkShip, boolean gameOver) {

    public enum Type {
        MISS,
        HIT,
        SUNK,
        ALREADY_SHOT
    }

    public static ShotOutcome miss() {
        return new ShotOutcome(Type.MISS, null, false);
    }

    public static ShotOutcome hit() {
        return new ShotOutcome(Type.HIT, null, false);
    }

    public static ShotOutcome sunk(ShipType shipType, boolean gameOver) {
        return new ShotOutcome(Type.SUNK, shipType, gameOver);
    }

    public static ShotOutcome alreadyShot() {
        return new ShotOutcome(Type.ALREADY_SHOT, null, false);
    }
}
