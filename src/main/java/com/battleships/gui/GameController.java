package com.battleships.gui;

import com.battleships.model.Board;
import com.battleships.model.CellState;
import com.battleships.model.Coordinate;
import com.battleships.model.ShotOutcome;
import com.battleships.model.TrackingGrid;
import com.battleships.net.GamePeer;
import com.battleships.net.HostPeer;
import com.battleships.net.JoinerPeer;
import com.battleships.net.Protocol;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.util.Random;

/**
 * Glues the model (Board/TrackingGrid), the network layer (GamePeer), and
 * the three GUI screens together. All peer callbacks arrive on background
 * threads and are marshalled onto the EDT before touching Swing or state.
 */
public final class GameController {

    private final MainFrame frame;
    private final Random random = new Random();

    private GamePeer peer;
    private boolean isHost;
    private boolean localReady;
    private boolean remoteReady;
    private boolean myTurn;
    private Coordinate pendingShot;
    private TrackingGrid trackingGrid;

    public GameController(MainFrame frame) {
        this.frame = frame;
        frame.startPanel().setOnHostRequested(this::hostGame);
        frame.startPanel().setOnJoinRequested(this::joinGame);
        frame.placementPanel().setOnReady(this::onLocalReady);
        frame.gamePanel().setOnEnemyCellClicked(this::onEnemyCellClicked);
    }

    // ---- connection setup ----------------------------------------------

    private void hostGame(int port) {
        frame.startPanel().setControlsEnabled(false);
        frame.startPanel().setStatus("Starting server on port " + port + "...");
        try {
            HostPeer hostPeer = HostPeer.create(port);
            frame.startPanel().setStatus("Waiting for opponent to connect on port " + hostPeer.getLocalPort() + "...");
            Thread thread = new Thread(() -> {
                try {
                    hostPeer.acceptConnection();
                    SwingUtilities.invokeLater(() -> onConnected(hostPeer, true));
                } catch (Exception e) {
                    SwingUtilities.invokeLater(() -> onConnectFailed(e));
                }
            }, "ws-host-accept");
            thread.setDaemon(true);
            thread.start();
        } catch (Exception e) {
            onConnectFailed(e);
        }
    }

    private void joinGame(String host, int port) {
        frame.startPanel().setControlsEnabled(false);
        frame.startPanel().setStatus("Connecting to " + host + ":" + port + "...");
        JoinerPeer.connect(host, port,
                joinerPeer -> SwingUtilities.invokeLater(() -> onConnected(joinerPeer, false)),
                error -> SwingUtilities.invokeLater(() -> onConnectFailed(error)));
    }

    private void onConnectFailed(Throwable error) {
        frame.startPanel().setControlsEnabled(true);
        frame.startPanel().setStatus("Connection failed: " + error.getMessage());
    }

    private void onConnected(GamePeer connectedPeer, boolean host) {
        this.peer = connectedPeer;
        this.isHost = host;
        this.localReady = false;
        this.remoteReady = false;
        this.trackingGrid = new TrackingGrid();

        peer.setOnMessage(line -> SwingUtilities.invokeLater(() -> handleMessage(line)));
        peer.setOnClose(() -> SwingUtilities.invokeLater(this::handleDisconnect));

        frame.startPanel().setControlsEnabled(true);
        frame.startPanel().setStatus(" ");
        frame.placementPanel().resetForNewGame();
        frame.gamePanel().resetForNewGame();
        frame.showPlacement();
    }

    // ---- placement phase --------------------------------------------------

    private void onLocalReady() {
        localReady = true;
        frame.placementPanel().setWaiting(true);
        peer.send(Protocol.READY);
        maybeStartGame();
    }

    private void maybeStartGame() {
        if (!(localReady && remoteReady)) {
            return;
        }
        if (isHost) {
            boolean hostGoesFirst = random.nextBoolean();
            peer.send(Protocol.start(hostGoesFirst));
            beginGame(hostGoesFirst);
        }
        // The joining side waits for the START message from the host.
    }

    private void beginGame(boolean hostGoesFirst) {
        myTurn = (isHost == hostGoesFirst);
        Board ownBoard = frame.placementPanel().getBoard();
        for (int row = 0; row < Coordinate.SIZE; row++) {
            for (int col = 0; col < Coordinate.SIZE; col++) {
                Coordinate c = new Coordinate(row, col);
                frame.gamePanel().updateOwnCell(c, ownBoard.stateAt(c));
            }
        }
        frame.gamePanel().appendLog("Game started. " + (myTurn ? "You go first." : "Opponent goes first."));
        updateTurnUi();
        frame.showGame();
    }

    private void updateTurnUi() {
        frame.gamePanel().setStatus(myTurn ? "Your turn - fire at the enemy waters" : "Opponent's turn - waiting...");
        frame.gamePanel().setEnemyBoardEnabled(myTurn);
    }

    // ---- gameplay: firing ---------------------------------------------

    private void onEnemyCellClicked(Coordinate c) {
        if (!myTurn || trackingGrid.alreadyShot(c)) {
            return;
        }
        pendingShot = c;
        frame.gamePanel().setEnemyBoardEnabled(false);
        frame.gamePanel().appendLog("You fire at " + c + "...");
        peer.send(Protocol.shot(c));
    }

    // ---- incoming messages ----------------------------------------------

    private void handleMessage(String line) {
        if (line.equals(Protocol.READY)) {
            remoteReady = true;
            maybeStartGame();
        } else if (line.startsWith("START:")) {
            beginGame(Protocol.parseStartHostGoesFirst(line));
        } else if (line.startsWith("SHOT:")) {
            handleIncomingShot(Protocol.parseShot(line));
        } else if (line.startsWith("RESULT:")) {
            handleIncomingResult(Protocol.parseResult(line));
        } else if (line.equals(Protocol.BYE)) {
            handleDisconnect();
        }
    }

    private void handleIncomingShot(Coordinate c) {
        Board ownBoard = frame.placementPanel().getBoard();
        ShotOutcome outcome = ownBoard.receiveShot(c);
        frame.gamePanel().updateOwnCell(c, ownBoard.stateAt(c));
        frame.gamePanel().appendLog("Opponent fires at " + c + ": " + describe(outcome));
        peer.send(Protocol.result(outcome));

        if (outcome.gameOver()) {
            endGame(false);
            return;
        }
        myTurn = true;
        updateTurnUi();
    }

    private void handleIncomingResult(Protocol.ParsedResult result) {
        Coordinate c = pendingShot;
        CellState state = switch (result.type()) {
            case "MISS" -> CellState.MISS;
            case "HIT" -> CellState.HIT;
            default -> CellState.SUNK; // SUNK or WIN
        };
        trackingGrid.mark(c, state);
        frame.gamePanel().updateEnemyCell(c, state);
        frame.gamePanel().appendLog("Result at " + c + ": " + describeResult(result));

        if (result.type().equals("WIN")) {
            endGame(true);
            return;
        }
        myTurn = false;
        updateTurnUi();
    }

    private String describe(ShotOutcome outcome) {
        return switch (outcome.type()) {
            case MISS -> "Wasser";
            case HIT -> "Treffer";
            case SUNK -> "Treffer, versenkt (" + outcome.sunkShip().germanName() + ")";
            case ALREADY_SHOT -> "already shot";
        };
    }

    private String describeResult(Protocol.ParsedResult result) {
        return switch (result.type()) {
            case "MISS" -> "Wasser";
            case "HIT" -> "Treffer";
            case "SUNK" -> "Treffer, versenkt (" + result.sunkShip().germanName() + ")";
            case "WIN" -> "Treffer, versenkt (" + result.sunkShip().germanName() + ") - you win!";
            default -> result.type();
        };
    }

    // ---- end of game / disconnect ---------------------------------------

    private void endGame(boolean won) {
        frame.gamePanel().setEnemyBoardEnabled(false);
        frame.gamePanel().setStatus(won ? "You win!" : "You lose.");
        int choice = JOptionPane.showConfirmDialog(frame,
                (won ? "You sank the entire enemy fleet. You win!" : "Your entire fleet was sunk. You lose.")
                        + "\nReturn to the start screen?",
                "Game over", JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) {
            returnToStart();
        }
    }

    private void handleDisconnect() {
        if (peer == null) {
            return;
        }
        JOptionPane.showMessageDialog(frame, "Opponent disconnected.", "Connection lost", JOptionPane.WARNING_MESSAGE);
        returnToStart();
    }

    private void returnToStart() {
        if (peer != null) {
            peer.setOnClose(() -> { });
            peer.close();
            peer = null;
        }
        localReady = false;
        remoteReady = false;
        frame.placementPanel().resetForNewGame();
        frame.gamePanel().resetForNewGame();
        frame.startPanel().setControlsEnabled(true);
        frame.startPanel().setStatus(" ");
        frame.showStart();
    }
}
