package com.battleships.gui;

import com.battleships.model.CellState;
import com.battleships.model.Coordinate;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;

/** A reusable clickable 10x10 grid with A-J / 1-10 labels. */
public final class BoardPanel extends JPanel {

    public interface CellClickListener {
        void onCellClicked(Coordinate c);
    }

    private static final Color WATER = new Color(0x1F6FB2);
    private static final Color SHIP = new Color(0x4B4B4B);
    private static final Color HIT = new Color(0xE74C3C);
    private static final Color SUNK = new Color(0x7F1D1D);
    private static final Color LABEL_BG = new Color(0xEDEDED);

    private final int size;
    private final JButton[][] buttons;
    private CellClickListener clickListener = c -> { };

    public BoardPanel(int size) {
        this.size = size;
        this.buttons = new JButton[size][size];
        setLayout(new GridLayout(size + 1, size + 1, 2, 2));

        add(cornerLabel());
        for (int col = 0; col < size; col++) {
            add(headerLabel(String.valueOf((char) ('A' + col))));
        }
        for (int row = 0; row < size; row++) {
            add(headerLabel(String.valueOf(row + 1)));
            for (int col = 0; col < size; col++) {
                JButton button = new JButton();
                button.setPreferredSize(new Dimension(34, 34));
                button.setMargin(new Insets(0, 0, 0, 0));
                button.setBackground(WATER);
                button.setOpaque(true);
                button.setBorderPainted(false);
                button.setFocusPainted(false);
                button.setFont(button.getFont().deriveFont(Font.BOLD));
                final int r = row;
                final int c = col;
                button.addActionListener(e -> clickListener.onCellClicked(new Coordinate(r, c)));
                buttons[row][col] = button;
                add(button);
            }
        }
    }

    private JLabel cornerLabel() {
        JLabel label = new JLabel("");
        label.setOpaque(true);
        label.setBackground(LABEL_BG);
        return label;
    }

    private JLabel headerLabel(String text) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setOpaque(true);
        label.setBackground(LABEL_BG);
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        return label;
    }

    public void setClickListener(CellClickListener listener) {
        this.clickListener = listener;
    }

    public void setCellState(Coordinate c, CellState state) {
        JButton button = buttons[c.row()][c.col()];
        switch (state) {
            case EMPTY -> {
                button.setBackground(WATER);
                button.setText("");
            }
            case SHIP -> {
                button.setBackground(SHIP);
                button.setText("");
            }
            case MISS -> {
                button.setBackground(WATER);
                button.setText("•");
                button.setForeground(Color.WHITE);
            }
            case HIT -> {
                button.setBackground(HIT);
                button.setText("✖");
                button.setForeground(Color.WHITE);
            }
            case SUNK -> {
                button.setBackground(SUNK);
                button.setText("✖");
                button.setForeground(Color.WHITE);
            }
        }
    }

    public void setCellEnabled(Coordinate c, boolean enabled) {
        buttons[c.row()][c.col()].setEnabled(enabled);
    }

    public void setAllEnabled(boolean enabled) {
        for (JButton[] row : buttons) {
            for (JButton button : row) {
                button.setEnabled(enabled);
            }
        }
    }

    public void reset() {
        for (int row = 0; row < size; row++) {
            for (int col = 0; col < size; col++) {
                setCellState(new Coordinate(row, col), CellState.EMPTY);
            }
        }
    }
}
