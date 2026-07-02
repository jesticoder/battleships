package com.battleships.net;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.function.Consumer;

/**
 * The hosting side of a match: a hand-rolled WebSocket server. Call
 * {@link #create(int)} on any thread, then {@link #acceptConnection()} on a
 * background thread since it blocks until a peer connects.
 */
public final class HostPeer implements GamePeer {

    private final ServerSocket serverSocket;
    private Socket socket;
    private InputStream in;
    private OutputStream out;
    private volatile Consumer<String> onMessage = s -> { };
    private volatile Runnable onClose = () -> { };
    private volatile boolean closed = false;

    private HostPeer(ServerSocket serverSocket) {
        this.serverSocket = serverSocket;
    }

    public static HostPeer create(int port) throws IOException {
        return new HostPeer(new ServerSocket(port));
    }

    public int getLocalPort() {
        return serverSocket.getLocalPort();
    }

    /** Blocks until a peer connects and the WebSocket handshake completes. */
    public void acceptConnection() throws IOException {
        socket = serverSocket.accept();
        in = socket.getInputStream();
        out = socket.getOutputStream();
        WsFrameCodec.performHandshake(in, out);
        Thread reader = new Thread(this::readLoop, "ws-host-reader");
        reader.setDaemon(true);
        reader.start();
    }

    private void readLoop() {
        try {
            while (!closed) {
                String message = WsFrameCodec.readMessage(in, out);
                if (message == null) {
                    break;
                }
                onMessage.accept(message);
            }
        } catch (IOException e) {
            // connection dropped; fall through to close handling
        } finally {
            handleClose();
        }
    }

    private void handleClose() {
        if (closed) {
            return;
        }
        closed = true;
        try {
            socket.close();
        } catch (IOException ignored) {
        }
        try {
            serverSocket.close();
        } catch (IOException ignored) {
        }
        onClose.run();
    }

    @Override
    public void send(String line) {
        try {
            WsFrameCodec.writeTextFrame(out, line);
        } catch (IOException e) {
            handleClose();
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
        try {
            if (out != null) {
                WsFrameCodec.writeCloseFrame(out);
            }
        } catch (IOException ignored) {
        }
        handleClose();
    }
}
