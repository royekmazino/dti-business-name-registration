package com.dti.registration.network;

/**
 * Demo-day connection settings — edit the line below in NetBeans, then run the app.
 *
 * <p>Typical two-PC demo:</p>
 * <ul>
 *   <li>Server PC (also the admin app): keep {@code SERVER_IP = "127.0.0.1"}.</li>
 *   <li>Applicant PC: type the IP address printed in the server window
 *       (e.g. {@code "192.168.1.59"}) into {@link #SERVER_IP}.</li>
 * </ul>
 *
 * <p>Only edit this file on the PC where you run the app. When
 * {@link #AUTO_CONNECT} is true, the app tries to connect as soon as it starts.
 * If the server is not reachable, the app stays usable in local mode and shows
 * the reason on the login screen; the manual Connect button also still works.</p>
 */
public final class NetworkSettings {

    /** IP address of the PC running {@code ServerMain}. Use "127.0.0.1" on the same PC. */
    public static final String SERVER_IP = "127.0.0.1";

    /** Port printed by the server window (default 5050). */
    public static final int SERVER_PORT = 5050;

    /** true = connect automatically when the app starts. */
    public static final boolean AUTO_CONNECT = true;

    private NetworkSettings() {
    }
}
