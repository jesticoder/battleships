package com.battleships.net;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.concurrent.CompletionStage;
import java.util.function.Consumer;

/**
 * The joining side of a match: wraps the JDK's built-in WebSocket client
 * (java.net.http.WebSocket), which already implements the full RFC 6455
 * client protocol, so no hand-rolled framing is needed here.
 */
public final class JoinerPeer implements GamePeer {

    private final HttpClient client = HttpClient.newHttpClient();
    private final StringBuilder textBuffer = new StringBuilder();
    private WebSocket webSocket;
    private volatile Consumer<String> onMessage = s -> { };
    private volatile Runnable onClose = () -> { };

    private JoinerPeer() {
    }

    public static void connect(String host, int port, Consumer<JoinerPeer> onConnected, Consumer<Throwable> onError) {
        JoinerPeer peer = new JoinerPeer();
        URI uri = URI.create("ws://" + host + ":" + port + "/");
        peer.client.newWebSocketBuilder()
                .buildAsync(uri, peer.new Listener())
                .thenAccept(ws -> {
                    peer.webSocket = ws;
                    onConnected.accept(peer);
                })
                .exceptionally(ex -> {
                    onError.accept(ex);
                    return null;
                });
    }

    private final class Listener implements WebSocket.Listener {

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            textBuffer.append(data);
            if (last) {
                String message = textBuffer.toString();
                textBuffer.setLength(0);
                onMessage.accept(message);
            }
            webSocket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            onClose.run();
            return null;
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            onClose.run();
        }
    }

    @Override
    public void send(String line) {
        if (webSocket != null) {
            webSocket.sendText(line, true);
        }
    }

    @Override
    public void setOnMessage(Consumer<String> onMessage) {
        this.onMessage = onMessage;
    }

    @Override
    public void setOnClose(Runnable onClose) {
        this.onClose = onClose;
    }

    @Override
    public void close() {
        if (webSocket != null) {
            webSocket.sendClose(WebSocket.NORMAL_CLOSURE, "bye");
        }
    }
}
