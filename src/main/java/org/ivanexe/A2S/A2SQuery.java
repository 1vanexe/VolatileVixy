package org.ivanexe.A2S;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Minimal client for Valve's A2S_INFO query protocol (no external dependencies).
 *
 * Used to ask a Source-engine-family game server (Valheim included) whether it's
 * up and accepting queries, without needing the game's own REST/RCON API.
 *
 * Query port is conventionally the game port + 1 (e.g. game port 2456 -> query port 2457).
 */
public final class A2SQuery {

    private static final byte[] REQUEST_HEADER = {
            (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, 0x54
    };
    private static final byte[] REQUEST_PAYLOAD =
            "Source Engine Query\0".getBytes(StandardCharsets.US_ASCII);

    private static final byte RESPONSE_TYPE_CHALLENGE = 0x41; // 'A'
    private static final byte RESPONSE_TYPE_INFO = 0x49;      // 'I'

    private A2SQuery() {
        // static utility, not instantiable
    }

    /** Immutable result of a successful A2S_INFO query. */
    public record A2SInfo(String serverName, String map, int players, int maxPlayers) {}

    /**
     * Sends an A2S_INFO query and blocks until a response arrives or the timeout expires.
     *
     * @throws SocketTimeoutException if the server didn't respond within timeoutMs
     *         (treat this as "not ready yet" during a startup poll, not a hard failure)
     * @throws IOException for any other network or protocol error
     */
    public static A2SInfo query(String host, int queryPort, int timeoutMs) throws IOException {
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setSoTimeout(timeoutMs);
            InetAddress address = InetAddress.getByName(host);

            ByteBuffer response = ByteBuffer
                    .wrap(sendAndReceive(socket, address, queryPort, buildRequest(null)))
                    .order(ByteOrder.LITTLE_ENDIAN);

            response.getInt(); // 0xFFFFFFFF header, ignored
            byte type = response.get();

            // Modern Source servers require an anti-spoofing challenge round-trip
            // before they'll hand back real info.
            if (type == RESPONSE_TYPE_CHALLENGE) {
                byte[] challenge = new byte[4];
                response.get(challenge);

                response = ByteBuffer
                        .wrap(sendAndReceive(socket, address, queryPort, buildRequest(challenge)))
                        .order(ByteOrder.LITTLE_ENDIAN);
                response.getInt();
                type = response.get();
            }

            if (type != RESPONSE_TYPE_INFO) {
                throw new IOException("Unexpected A2S response type: 0x" + Integer.toHexString(type));
            }

            response.get(); // protocol version, unused
            String serverName = readCString(response);
            String map = readCString(response);
            readCString(response); // game folder, unused
            readCString(response); // game description, unused
            response.getShort();   // steam app id, unused
            int players = response.get() & 0xFF;
            int maxPlayers = response.get() & 0xFF;

            return new A2SInfo(serverName, map, players, maxPlayers);
        }
    }

    private static byte[] buildRequest(byte[] challenge) {
        int len = REQUEST_HEADER.length + REQUEST_PAYLOAD.length + (challenge != null ? 4 : 0);
        ByteBuffer buf = ByteBuffer.allocate(len);
        buf.put(REQUEST_HEADER);
        buf.put(REQUEST_PAYLOAD);
        if (challenge != null) {
            buf.put(challenge);
        }
        return buf.array();
    }

    private static byte[] sendAndReceive(DatagramSocket socket, InetAddress address, int port, byte[] request)
            throws IOException {
        socket.send(new DatagramPacket(request, request.length, address, port));

        byte[] buffer = new byte[1400]; // A2S_INFO responses fit in a single packet
        DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
        socket.receive(packet);
        return Arrays.copyOf(packet.getData(), packet.getLength());
    }

    private static String readCString(ByteBuffer buf) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte b;
        while ((b = buf.get()) != 0) {
            bytes.write(b);
        }
        return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
    }
}
