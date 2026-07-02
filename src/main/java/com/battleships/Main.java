package com.battleships;

import com.battleships.gui.GameController;
import com.battleships.gui.MainFrame;

import javax.swing.SwingUtilities;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            new GameController(frame);
            frame.setVisible(true);
        });
    }
}
