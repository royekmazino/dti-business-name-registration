package com.dti.registration.network;

import java.io.Serial;
import java.io.Serializable;

/**
 * One server → client reply, sent as a serialized object over the same socket.
 *
 * <p>{@code success} false means {@code message} is a friendly, user-facing
 * explanation (usually a {@code ValidationException} text from the local
 * services). On success, {@code payload} carries the result — a {@code User},
 * {@code Application}, {@code Payment}, {@code Certificate}, a
 * {@code List<Application>}, a {@code Boolean}, or {@code null} — and
 * {@code sessionToken} is set only by a successful LOGIN.</p>
 */
public class Response implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final boolean success;
    private final String message;
    private final String sessionToken;
    private final Object payload;

    private Response(boolean success, String message, String sessionToken, Object payload) {
        this.success = success;
        this.message = message;
        this.sessionToken = sessionToken;
        this.payload = payload;
    }

    /** Successful reply without a new session token. */
    public static Response ok(Object payload) {
        return new Response(true, null, null, payload);
    }

    /** Successful LOGIN reply: payload = the logged-in user, token = new session. */
    public static Response okWithToken(Object payload, String sessionToken) {
        return new Response(true, null, sessionToken, payload);
    }

    /** Failed reply; the message is shown to the user as-is. */
    public static Response error(String message) {
        return new Response(false, message, null, null);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public String getSessionToken() {
        return sessionToken;
    }

    public Object getPayload() {
        return payload;
    }
}
