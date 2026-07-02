package com.battleships.gui;

import com.battleships.model.Board;
import com.battleships.model.CellState;
import com.battleships.model.Coordinate;
import com.battleships.model.Orientation;
import com.battleships.model.ShipType;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.ButtonGroup;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Toolkit;
import java.util.EnumMap;
import java.util.Map;

/** Fleet placement screen: pick a ship, orientation, click the board to place it. */
public final class PlacementPanel extends JPanel {

    private final Board board = new Board();
    private final BoardPanel boardPanel = new BoardPanel(Coordinate.SIZE);
    private final Map<ShipType, JRadioButton> shipButtons = new EnumMap<>(ShipType.class);
    private final Map<ShipType, JLabel> countLabels = new EnumMap<>(ShipType.class);
    private final JButton orientationButton = new JButton();
    private final JButton randomizeButton = new JButton("Randomize");
    private final JButton resetButton = new JButton("Reset");
    private final JButton readyButton = new JButton("Ready");
    private final JLabel hintLabel = new JLabel(" ");

    private ShipType selectedType = ShipType.BATTLESHIP;
    private Orientation orientation = Orientation.HORIZONTAL;
    private Runnable onReady = () -> { };

    public PlacementPanel() {
        setLayout(new BorderLayout(16, 16));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JLabel title = new JLabel("Place your fleet");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        add(title, BorderLayout.NORTH);

        add(boardPanel, BorderLayout.CENTER);
        add(buildSidePanel(), BorderLayout.EAST);

        boardPanel.setClickListener(this::attemptPlacement);
        updateOrientationButtonText();
        refresh();
    }

    private JPanel buildSidePanel() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));

        JLabel fleetLabel = new JLabel("Fleet");
        fleetLabel.setFont(fleetLabel.getFont().deriveFont(Font.BOLD));
        side.add(fleetLabel);
        side.add(Box.createVerticalStrut(6));

        ButtonGroup group = new ButtonGroup();
        for (ShipType type : ShipType.values()) {
            JPanel row = new JPanel(new BorderLayout(6, 0));
            JRadioButton radio = new JRadioButton(type.germanName() + " (" + type.size() + ")");
            radio.addActionListener(e -> selectedType = type);
            if (type == selectedType) {
                radio.setSelected(true);
            }
            group.add(radio);
            shipButtons.put(type, radio);
            JLabel countLabel = new JLabel();
            countLabels.put(type, countLabel);
            row.add(radio, BorderLayout.WEST);
            row.add(countLabel, BorderLayout.EAST);
            side.add(row);
        }

        side.add(Box.createVerticalStrut(16));
        orientationButton.addActionListener(e -> {
            orientation = orientation.opposite();
            updateOrientationButtonText();
        });
        side.add(orientationButton);

        side.add(Box.createVerticalStrut(16));
        randomizeButton.addActionListener(e -> {
            board.randomizeFleet();
            refresh();
        });
        side.add(randomizeButton);

        side.add(Box.createVerticalStrut(6));
        resetButton.addActionListener(e -> {
            board.clear();
            refresh();
        });
        side.add(resetButton);

        side.add(Box.createVerticalStrut(16));
        hintLabel.setForeground(Color.RED.darker());
        side.add(hintLabel);

        side.add(Box.createVerticalGlue());
        readyButton.setEnabled(false);
        readyButton.addActionListener(e -> onReady.run());
        side.add(readyButton);

        return side;
    }

    private void updateOrientationButtonText() {
        orientationButton.setText("Orientation: " + (orientation == Orientation.HORIZONTAL ? "Horizontal →" : "Vertical ↓"));
    }

    private void attemptPlacement(Coordinate c) {
        if (board.place(selectedType, c, orientation)) {
            hintLabel.setText(" ");
            refresh();
            selectNextAvailableType();
        } else {
            showHint("Can't place " + selectedType.germanName() + " there.");
            Toolkit.getDefaultToolkit().beep();
        }
    }

    private void selectNextAvailableType() {
        if (board.remainingCount(selectedType) > 0) {
            return;
        }
        for (ShipType type : ShipType.values()) {
            if (board.remainingCount(type) > 0) {
                selectedType = type;
                shipButtons.get(type).setSelected(true);
                return;
            }
        }
    }

    private void showHint(String text) {
        hintLabel.setText("<html>" + text + "</html>");
        Timer timer = new Timer(2500, e -> hintLabel.setText(" "));
        timer.setRepeats(false);
        timer.start();
    }

    private void refresh() {
        for (int row = 0; row < Coordinate.SIZE; row++) {
            for (int col = 0; col < Coordinate.SIZE; col++) {
                Coordinate c = new Coordinate(row, col);
                CellState state = board.stateAt(c);
                boardPanel.setCellState(c, state == CellState.HIT || state == CellState.SUNK ? CellState.SHIP : state);
            }
        }
        for (ShipType type : ShipType.values()) {
            int remaining = board.remainingCount(type);
            countLabels.get(type).setText("x" + remaining);
            shipButtons.get(type).setEnabled(remaining > 0);
        }
        selectNextAvailableType();
        readyButton.setEnabled(board.isFleetComplete());
    }

    public Board getBoard() {
        return board;
    }

    public void setOnReady(Runnable callback) {
        this.onReady = callback;
    }

    public void resetForNewGame() {
        board.clear();
        selectedType = ShipType.BATTLESHIP;
        orientation = Orientation.HORIZONTAL;
        updateOrientationButtonText();
        refresh();
        setWaiting(false);
    }

    public void setWaiting(boolean waiting) {
        readyButton.setEnabled(!waiting && board.isFleetComplete());
        readyButton.setText(waiting ? "Waiting for opponent..." : "Ready");
        randomizeButton.setEnabled(!waiting);
        resetButton.setEnabled(!waiting);
        boardPanel.setAllEnabled(!waiting);
        for (Map.Entry<ShipType, JRadioButton> entry : shipButtons.entrySet()) {
            entry.getValue().setEnabled(!waiting && board.remainingCount(entry.getKey()) > 0);
        }
    }
}
