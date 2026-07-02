package com.battleships.gui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.TitledBorder;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Enumeration;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;

/** Landing screen: host a game or join one by address. */
public final class StartPanel extends JPanel {

    private final JTextField hostPortField = new JTextField("8765", 6);
    private final JTextField joinAddressField = new JTextField("127.0.0.1", 12);
    private final JTextField joinPortField = new JTextField("8765", 6);
    private final JButton hostButton = new JButton("Host Game");
    private final JButton joinButton = new JButton("Join Game");
    private final JLabel statusLabel = new JLabel(" ", SwingConstants.CENTER);

    private IntConsumer onHostRequested = p -> { };
    private BiConsumer<String, Integer> onJoinRequested = (h, p) -> { };

    public StartPanel() {
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JLabel title = new JLabel("Schiffe versenken", SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 28f));
        add(title, BorderLayout.NORTH);

        JPanel center = new JPanel(new GridLayout(1, 2, 24, 0));
        center.add(buildHostPanel());
        center.add(buildJoinPanel());
        add(center, BorderLayout.CENTER);

        add(statusLabel, BorderLayout.SOUTH);

        hostButton.addActionListener(e -> {
            int port = parsePort(hostPortField.getText());
            if (port > 0) {
                onHostRequested.accept(port);
            } else {
                setStatus("Invalid port");
            }
        });
        joinButton.addActionListener(e -> {
            int port = parsePort(joinPortField.getText());
            String address = joinAddressField.getText().trim();
            if (port > 0 && !address.isEmpty()) {
                onJoinRequested.accept(address, port);
            } else {
                setStatus("Invalid address or port");
            }
        });
    }

    private JPanel buildHostPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Host", TitledBorder.CENTER, TitledBorder.TOP));
        GridBagConstraints gbc = baseConstraints();

        gbc.gridy = 0;
        panel.add(new JLabel("Your local address: " + localAddressHint()), gbc);

        gbc.gridy = 1;
        JPanel portRow = new JPanel();
        portRow.add(new JLabel("Port:"));
        portRow.add(hostPortField);
        panel.add(portRow, gbc);

        gbc.gridy = 2;
        panel.add(hostButton, gbc);

        return panel;
    }

    private JPanel buildJoinPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Join", TitledBorder.CENTER, TitledBorder.TOP));
        GridBagConstraints gbc = baseConstraints();

        gbc.gridy = 0;
        JPanel addressRow = new JPanel();
        addressRow.add(new JLabel("Host address:"));
        addressRow.add(joinAddressField);
        panel.add(addressRow, gbc);

        gbc.gridy = 1;
        JPanel portRow = new JPanel();
        portRow.add(new JLabel("Port:"));
        portRow.add(joinPortField);
        panel.add(portRow, gbc);

        gbc.gridy = 2;
        panel.add(joinButton, gbc);

        return panel;
    }

    private GridBagConstraints baseConstraints() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        return gbc;
    }

    private static int parsePort(String text) {
        try {
            int port = Integer.parseInt(text.trim());
            return (port > 0 && port <= 65535) ? port : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static String localAddressHint() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                if (!ni.isUp() || ni.isLoopback()) {
                    continue;
                }
                Enumeration<InetAddress> addresses = ni.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr.getAddress().length == 4) {
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "unknown (check your OS network settings)";
    }

    public void setOnHostRequested(IntConsumer callback) {
        this.onHostRequested = callback;
    }

    public void setOnJoinRequested(BiConsumer<String, Integer> callback) {
        this.onJoinRequested = callback;
    }

    public void setStatus(String text) {
        statusLabel.setText(text);
    }

    public void setControlsEnabled(boolean enabled) {
        hostButton.setEnabled(enabled);
        joinButton.setEnabled(enabled);
    }
}
