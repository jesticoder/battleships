package com.battleships.net;

import com.battleships.model.Coordinate;
import com.battleships.model.ShipType;
import com.battleships.model.ShotOutcome;

/**
 * Tiny colon-delimited line protocol carried over WebSocket text frames.
 * There are only a handful of fixed message shapes, so a real JSON parser
 * would be pure overhead:
 *
 * READY                            - sender has finished placing their fleet
 * START:HOST | START:CLIENT        - host tells both sides who shoots first
 * SHOT:<row>:<col>                 - sender fires at this cell
 * RESULT:MISS
 * RESULT:HIT
 * RESULT:SUNK:<SHIPTYPE>
 * RESULT:WIN:<SHIPTYPE>            - that shot both sank the last ship and won the game
 * BYE                              - sender is leaving intentionally
 */
public final class Protocol {

    private Protocol() {
    }

    public static final String READY = "READY";
    public static final String BYE = "BYE";

    public static String start(boolean hostGoesFirst) {
        return "START:" + (hostGoesFirst ? "HOST" : "CLIENT");
    }

    public static boolean parseStartHostGoesFirst(String line) {
        String[] parts = line.split(":");
        return parts.length == 2 && parts[1].equals("HOST");
    }

    public static String shot(Coordinate c) {
        return "SHOT:" + c.row() + ":" + c.col();
    }

    public static Coordinate parseShot(String line) {
        String[] parts = line.split(":");
        int row = Integer.parseInt(parts[1]);
        int col = Integer.parseInt(parts[2]);
        return new Coordinate(row, col);
    }

    public static String result(ShotOutcome outcome) {
        StringBuilder sb = new StringBuilder("RESULT:");
        sb.append(outcome.gameOver() ? "WIN" : outcome.type().name());
        if (outcome.sunkShip() != null) {
            sb.append(':').append(outcome.sunkShip().name());
        }
        return sb.toString();
    }

    public record ParsedResult(String type, ShipType sunkShip) {
    }

    public static ParsedResult parseResult(String line) {
        String[] parts = line.split(":");
        String type = parts[1];
        ShipType sunkShip = parts.length > 2 ? ShipType.valueOf(parts[2]) : null;
        return new ParsedResult(type, sunkShip);
    }
}
