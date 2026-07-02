package com.battleships.model;

/** A single grid cell. Displayed German-style as a column letter (A-J) followed by a row number (1-10). */
public record Coordinate(int row, int col) {

    public static final int SIZE = 10;

    public Coordinate {
        if (row < 0 || row >= SIZE || col < 0 || col >= SIZE) {
            throw new IllegalArgumentException("Coordinate out of bounds: row=" + row + " col=" + col);
        }
    }

    public static boolean isInBounds(int row, int col) {
        return row >= 0 && row < SIZE && col >= 0 && col < SIZE;
    }

    /** Parses labels like "C3" (col letter, row number, 1-based). */
    public static Coordinate parse(String label) {
        if (label == null || label.length() < 2) {
            throw new IllegalArgumentException("Invalid coordinate: " + label);
        }
        char colChar = Character.toUpperCase(label.charAt(0));
        int col = colChar - 'A';
        int row;
        try {
            row = Integer.parseInt(label.substring(1)) - 1;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid coordinate: " + label, e);
        }
        return new Coordinate(row, col);
    }

    @Override
    public String toString() {
        return "" + (char) ('A' + col) + (row + 1);
    }
}
