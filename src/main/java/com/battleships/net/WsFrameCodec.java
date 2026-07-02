package com.battleships.net;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/**
 * Minimal hand-rolled RFC 6455 WebSocket implementation for the server
 * (hosting) side: the HTTP upgrade handshake plus text-frame read/write.
 * No third-party dependency required. Fragmented text messages (continuation
 * frames) and pings are handled transparently; anything else closes the
 * connection.
 */
public final class WsFrameCodec {

    private static final String GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";

    private static final int OP_CONTINUATION = 0x0;
    private static final int OP_TEXT = 0x1;
    private static final int OP_CLOSE = 0x8;
    private static final int OP_PING = 0x9;
    private static final int OP_PONG = 0xA;

    private WsFrameCodec() {
    }

    /** Reads the HTTP upgrade request and writes the 101 Switching Protocols response. */
    public static void performHandshake(InputStream in, OutputStream out) throws IOException {
        String request = readHttpHeaders(in);
        String key = extractHeader(request, "Sec-WebSocket-Key");
        if (key == null) {
            throw new IOException("Missing Sec-WebSocket-Key header, not a WebSocket handshake");
        }
        String accept = computeAcceptKey(key);
        String response = "HTTP/1.1 101 Switching Protocols\r\n"
                + "Upgrade: websocket\r\n"
                + "Connection: Upgrade\r\n"
                + "Sec-WebSocket-Accept: " + accept + "\r\n\r\n";
        out.write(response.getBytes(StandardCharsets.US_ASCII));
        out.flush();
    }

    private static String readHttpHeaders(InputStream in) throws IOException {
        StringBuilder sb = new StringBuilder();
        int matched = 0;
        String terminator = "\r\n\r\n";
        while (matched < terminator.length()) {
            int b = in.read();
            if (b == -1) {
                throw new EOFException("Connection closed during WebSocket handshake");
            }
            sb.append((char) b);
            matched = (b == terminator.charAt(matched)) ? matched + 1 : (b == terminator.charAt(0) ? 1 : 0);
        }
        return sb.toString();
    }

    private static String extractHeader(String httpRequest, String name) {
        for (String line : httpRequest.split("\r\n")) {
            int colon = line.indexOf(':');
            if (colon > 0 && line.substring(0, colon).trim().equalsIgnoreCase(name)) {
                return line.substring(colon + 1).trim();
            }
        }
        return null;
    }

    private static String computeAcceptKey(String clientKey) {
        try {
            MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
            byte[] hash = sha1.digest((clientKey + GUID).getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 not available", e);
        }
    }

    /**
     * Reads frames until a complete text message is assembled, transparently
     * answering pings and swallowing pongs. Returns null if the peer closed
     * the connection (close frame or EOF).
     */
    public static String readMessage(InputStream in, OutputStream out) throws IOException {
        StringBuilder message = new StringBuilder();
        while (true) {
            Frame frame = readFrame(in);
            if (frame == null) {
                return null;
            }
            switch (frame.opcode) {
                case OP_TEXT, OP_CONTINUATION -> {
                    message.append(new String(frame.payload, StandardCharsets.UTF_8));
                    if (frame.fin) {
                        return message.toString();
                    }
                }
                case OP_PING -> writeFrame(out, OP_PONG, frame.payload);
                case OP_PONG -> { /* ignore */ }
                case OP_CLOSE -> {
                    writeFrame(out, OP_CLOSE, new byte[0]);
                    return null;
                }
                default -> throw new IOException("Unsupported WebSocket opcode: " + frame.opcode);
            }
        }
    }

    public static void writeTextFrame(OutputStream out, String text) throws IOException {
        writeFrame(out, OP_TEXT, text.getBytes(StandardCharsets.UTF_8));
    }

    public static void writeCloseFrame(OutputStream out) throws IOException {
        writeFrame(out, OP_CLOSE, new byte[0]);
    }

    private record Frame(boolean fin, int opcode, byte[] payload) {
    }

    private static Frame readFrame(InputStream in) throws IOException {
        int b0 = in.read();
        if (b0 == -1) {
            return null;
        }
        int b1 = requireByte(in);
        boolean fin = (b0 & 0x80) != 0;
        int opcode = b0 & 0x0F;
        boolean masked = (b1 & 0x80) != 0;
        long payloadLen = b1 & 0x7F;
        if (payloadLen == 126) {
            payloadLen = ((long) requireByte(in) << 8) | requireByte(in);
        } else if (payloadLen == 127) {
            payloadLen = 0;
            for (int i = 0; i < 8; i++) {
                payloadLen = (payloadLen << 8) | requireByte(in);
            }
        }
        byte[] maskKey = new byte[4];
        if (masked) {
            readFully(in, maskKey, 4);
        }
        byte[] payload = new byte[(int) payloadLen];
        readFully(in, payload, payload.length);
        if (masked) {
            for (int i = 0; i < payload.length; i++) {
                payload[i] ^= maskKey[i % 4];
            }
        }
        return new Frame(fin, opcode, payload);
    }

    private static void writeFrame(OutputStream out, int opcode, byte[] payload) throws IOException {
        // Server-to-client frames must NOT be masked (RFC 6455 5.1).
        out.write(0x80 | (opcode & 0x0F));
        int len = payload.length;
        if (len <= 125) {
            out.write(len);
        } else if (len <= 65535) {
            out.write(126);
            out.write((len >> 8) & 0xFF);
            out.write(len & 0xFF);
        } else {
            out.write(127);
            for (int shift = 56; shift >= 0; shift -= 8) {
                out.write((int) (((long) len >> shift) & 0xFF));
            }
        }
        out.write(payload);
        out.flush();
    }

    private static int requireByte(InputStream in) throws IOException {
        int b = in.read();
        if (b == -1) {
            throw new EOFException("Unexpected end of stream reading WebSocket frame");
        }
        return b;
    }

    private static void readFully(InputStream in, byte[] buf, int len) throws IOException {
        int offset = 0;
        while (offset < len) {
            int read = in.read(buf, offset, len - offset);
            if (read == -1) {
                throw new EOFException("Unexpected end of stream reading WebSocket frame payload");
            }
            offset += read;
        }
    }
}
