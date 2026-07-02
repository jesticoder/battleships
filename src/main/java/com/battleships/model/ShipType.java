package com.battleships.model;

/** The classic German "Schiffe versenken" fleet: 1+2+3+4 = 10 ships, 30 cells total. */
public enum ShipType {
    BATTLESHIP("Schlachtschiff", 5, 1),
    CRUISER("Kreuzer", 4, 2),
    DESTROYER("Zerstoerer", 3, 3),
    SUBMARINE("U-Boot", 2, 4);

    private final String germanName;
    private final int size;
    private final int count;

    ShipType(String germanName, int size, int count) {
        this.germanName = germanName;
        this.size = size;
        this.count = count;
    }

    public String germanName() {
        return germanName;
    }

    public int size() {
        return size;
    }

    public int count() {
        return count;
    }
}
