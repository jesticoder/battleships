package com.battleships.gui;

import com.battleships.model.CellState;
import com.battleships.model.Coordinate;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.function.Consumer;

/** Main gameplay screen: your board (read-only) next to the enemy board (clickable). */
public final class GamePanel extends JPanel {

    private final BoardPanel ownBoardPanel = new BoardPanel(Coordinate.SIZE);
    private final BoardPanel enemyBoardPanel = new BoardPanel(Coordinate.SIZE);
    private final JLabel statusLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JTextArea log = new JTextArea(10, 28);
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");

    private Consumer<Coordinate> onEnemyCellClicked = c -> { };

    public GamePanel() {
        setLayout(new BorderLayout(16, 16));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 18f));
        add(statusLabel, BorderLayout.NORTH);

        JPanel boards = new JPanel(new GridLayout(1, 2, 24, 0));
        boards.add(titled("Your Fleet", ownBoardPanel));
        boards.add(titled("Enemy Waters", enemyBoardPanel));
        add(boards, BorderLayout.CENTER);

        log.setEditable(false);
        log.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(log);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Log"));
        scrollPane.setPreferredSize(new java.awt.Dimension(280, 0));
        add(scrollPane, BorderLayout.EAST);

        ownBoardPanel.setAllEnabled(false);
        enemyBoardPanel.setClickListener(c -> onEnemyCellClicked.accept(c));
        setEnemyBoardEnabled(false);
    }

    private JPanel titled(String title, BoardPanel panel) {
        JPanel wrapper = new JPanel(new BorderLayout());
        JLabel label = new JLabel(title, SwingConstants.CENTER);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 14f));
        wrapper.add(label, BorderLayout.NORTH);
        wrapper.add(panel, BorderLayout.CENTER);
        return wrapper;
    }

    public void updateOwnCell(Coordinate c, CellState state) {
        ownBoardPanel.setCellState(c, state);
    }

    public void updateEnemyCell(Coordinate c, CellState state) {
        enemyBoardPanel.setCellState(c, state);
    }

    public void setEnemyCellEnabled(Coordinate c, boolean enabled) {
        enemyBoardPanel.setCellEnabled(c, enabled);
    }

    public void setEnemyBoardEnabled(boolean enabled) {
        enemyBoardPanel.setAllEnabled(enabled);
    }

    public void setStatus(String text) {
        statusLabel.setText(text);
    }

    public void appendLog(String message) {
        log.append("[" + timeFormat.format(new Date()) + "] " + message + "\n");
        log.setCaretPosition(log.getDocument().getLength());
    }

    public void setOnEnemyCellClicked(Consumer<Coordinate> callback) {
        this.onEnemyCellClicked = callback;
    }

    public void resetForNewGame() {
        ownBoardPanel.reset();
        enemyBoardPanel.reset();
        log.setText("");
        setEnemyBoardEnabled(false);
    }
}
