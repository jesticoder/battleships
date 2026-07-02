package com.battleships.net;

import java.util.function.Consumer;

/**
 * A live connection to the other player, regardless of whether this side is
 * hosting (WebSocket server) or joining (WebSocket client).
 */
public interface GamePeer {

    void send(String line);

    /** Registers the callback invoked for every incoming line. Not guaranteed to run on the EDT. */
    void setOnMessage(Consumer<String> onMessage);

    /** Registers the callback invoked once when the connection closes, for any reason. */
    void setOnClose(Runnable onClose);

    void close();
}
