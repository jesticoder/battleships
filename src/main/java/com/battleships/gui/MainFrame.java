package com.battleships.gui;

import javax.swing.JFrame;
import javax.swing.JPanel;
import java.awt.CardLayout;
import java.awt.Dimension;

/** Top-level window: swaps between the start, placement, and game screens. */
public final class MainFrame extends JFrame {

    private static final String CARD_START = "start";
    private static final String CARD_PLACEMENT = "placement";
    private static final String CARD_GAME = "game";

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final StartPanel startPanel = new StartPanel();
    private final PlacementPanel placementPanel = new PlacementPanel();
    private final GamePanel gamePanel = new GamePanel();

    public MainFrame() {
        super("Schiffe versenken");
        cards.add(startPanel, CARD_START);
        cards.add(placementPanel, CARD_PLACEMENT);
        cards.add(gamePanel, CARD_GAME);
        setContentPane(cards);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(760, 560));
        pack();
        setLocationRelativeTo(null);
    }

    public StartPanel startPanel() {
        return startPanel;
    }

    public PlacementPanel placementPanel() {
        return placementPanel;
    }

    public GamePanel gamePanel() {
        return gamePanel;
    }

    public void showStart() {
        cardLayout.show(cards, CARD_START);
    }

    public void showPlacement() {
        cardLayout.show(cards, CARD_PLACEMENT);
    }

    public void showGame() {
        cardLayout.show(cards, CARD_GAME);
    }
}
