# Schiffe versenken (Battleships)

A two-player German-rules "Schiffe versenken" (see https://de.wikipedia.org/wiki/Schiffe_versenken) with a Java 17 Swing GUI, playable over the network: one instance hosts, the other joins over a real WebSocket (RFC 6455) connection.

## Requirements

- JDK 17 or newer (needs `javac`, not just a JRE).

## Build & run

```
./build.sh   # compiles everything into out/ with --release 17
./run.sh     # builds if needed, then launches the app
```

No Maven/Gradle and no third-party libraries are used — everything is plain JDK.

## Playing a game

1. One player clicks **Host Game**, picks a port (default `8765`), and shares their local IP address (shown on screen) with the other player.
2. The other player clicks **Join Game** and enters that IP address and port.
3. Once connected, both players place their fleet:
   - 1x Schlachtschiff (5), 2x Kreuzer (4), 3x Zerstoerer (3), 4x U-Boot (2)
   - Select a ship, toggle orientation, click the board to place it (edges are fine, but ships may not touch each other, not even diagonally).
   - **Randomize** auto-places the whole fleet legally; **Reset** clears the board.
   - Click **Ready** once all 10 ships are placed.
4. Once both players are ready, the host is randomly assigned to go first. Turns strictly alternate — a hit does not grant another shot, matching the classic pen-and-paper ruleset.
5. Click a cell on **Enemy Waters** on your turn to fire. First to sink the opponent's entire fleet wins.

To play on a single machine for testing, run `./run.sh` twice, host with `127.0.0.1`/`8765` in one window and join with the same address from the other.

## Project layout

```
src/main/java/com/battleships/
  Main.java              entry point
  model/                 game rules: Board, Ship, ShotOutcome, TrackingGrid, ...
  net/                   WebSocket networking: hand-rolled server (WsFrameCodec/HostPeer),
                          JDK-built-in client (JoinerPeer), line protocol (Protocol)
  gui/                   Swing screens: MainFrame, StartPanel, PlacementPanel, GamePanel,
                          BoardPanel, and GameController which wires model+net+gui together
```
