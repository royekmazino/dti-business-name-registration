package com.dti.registration.network;

import com.dti.registration.service.ValidationException;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * The client side of the socket protocol: one short TCP connection per request.
 *
 * <p>Why a new connection per request? For a classroom demo it is the
 * simplest correct design: connect → send one serialized {@link Request} →
 * read one {@link Response} → close. The session token (issued at login)
 * is kept here and attached to every request automatically, so the remote
 * services never handle tokens themselves.</p>
 *
 * <p>Any connection problem becomes a friendly {@link ValidationException},
 * which the existing UI already knows how to display.</p>
 */
public class DTIClient {

    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final int READ_TIMEOUT_MS = 10000;

    private final String host;
    private final int port;
    private volatile String sessionToken;

    public DTIClient(String host, int port) {
        if (host == null || host.isBlank()) {
            throw new ValidationException("Server address must not be blank. Enter the server computer's IP address (see the server window).");
        }
        if (port < 1 || port > 65535) {
            throw new ValidationException("Invalid port number: " + port + ". Use a port between 1 and 65535 (default 5050).");
        }
        this.host = host.trim();
        this.port = port;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public String getSessionToken() {
        return sessionToken;
    }

    public void setSessionToken(String sessionToken) {
        this.sessionToken = sessionToken;
    }

    /** Tests reachability (used by the login screen's Connect button). */
    public void ping() {
        Response response = send(new Request(RequestType.PING));
        requireSuccess(response);
    }

    /**
     * Sends one request (with the current session token attached) and
     * returns the server's response. A fresh token in the response
     * (successful login) is stored automatically.
     */
    public synchronized Response send(Request request) {
        if (sessionToken != null) {
            request.setSessionToken(sessionToken);
        }
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
            socket.setSoTimeout(READ_TIMEOUT_MS);

            // Output stream FIRST (and flush) on both ends, otherwise the
            // ObjectInputStream constructors deadlock waiting for headers.
            ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
            out.writeObject(request);
            out.flush();

            ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
            Object reply = in.readObject();
            if (!(reply instanceof Response response)) {
                throw new ValidationException(
                        "The device at " + host + ":" + port + " answered, but it is not a DTI server.");
            }
            if (response.getSessionToken() != null) {
                this.sessionToken = response.getSessionToken();
            }
            return response;
        } catch (IOException | ClassNotFoundException e) {
            throw new ValidationException(
                    "Cannot contact the server at " + host + ":" + port + ". "
                            + "Make sure DTIServer is running on that device, the port matches, "
                            + "both devices are on the same network, and the firewall allows this app "
                            + "(private network).", e);
        }
    }

    /** @return the response if successful; throws its friendly message otherwise */
    public static Response requireSuccess(Response response) {
        if (response == null || !response.isSuccess()) {
            throw new ValidationException(response == null
                    ? "No response from the server."
                    : response.getMessage());
        }
        return response;
    }
}
