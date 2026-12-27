package com.dti.registration.network;

import com.dti.registration.data.DataStore;

import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;

/**
 * Console entry point for the central DTI server (run this on ONE device —
 * the admin PC or any classroom PC — and leave it running).
 *
 * <pre>
 *   mvn compile
 *   java -cp target/classes com.dti.registration.network.ServerMain [port]
 * </pre>
 *
 * <p>Default port 5050. The server owns {@code data/dti-data.ser} in the
 * folder it was started from. On the other devices, run the Swing app
 * ({@code mvn compile exec:java}), choose "Connect to server" on the login screen,
 * and enter this machine's IP address (printed below) + the port.
 * All devices must be on the same Wi-Fi/LAN. If Windows asks about the
 * firewall, allow the app on <b>private</b> networks only.</p>
 */
public final class ServerMain {

    public static final int DEFAULT_PORT = 5050;

    private ServerMain() {
    }

    public static void main(String[] args) throws InterruptedException {
        int port = DEFAULT_PORT;
        if (args.length > 0 && !args[0].isBlank()) {
            try {
                port = Integer.parseInt(args[0].trim());
            } catch (NumberFormatException e) {
                System.out.println("Invalid port '" + args[0] + "'. Usage: ServerMain [port], e.g. ServerMain 5050");
                return;
            }
        }

        DataStore dataStore = new DataStore();
        DTIServer server;
        try {
            server = new DTIServer(dataStore, port);
        } catch (IOException e) {
            System.out.println("Could not start the server on port " + port + ": " + e.getMessage());
            System.out.println("Is another server (or app) already using that port? Try: java -cp target/classes com.dti.registration.network.ServerMain 5051");
            return;
        }

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.close();
            System.out.println("[DTIServer] stopped. Data saved in " + dataStore.getFile().toAbsolutePath());
        }));

        server.start();
        System.out.println("=".repeat(64));
        System.out.println("DTI Business Name Registration - CENTRAL SERVER");
        System.out.println("Listening on port: " + server.getPort());
        System.out.println("Central data file: " + dataStore.getFile().toAbsolutePath());
        System.out.println("Devices on this network should connect to one of:");
        for (String address : lanAddresses()) {
            System.out.println("   " + address + " : " + server.getPort());
        }
        System.out.println("On applicant/admin devices: run the app (mvn compile exec:java),");
        System.out.println("choose 'Connect to server' on the login screen, enter the IP above.");
        System.out.println("Leave this window running. Stop with Ctrl+C.");
        System.out.println("=".repeat(64));

        new CountDownLatch(1).await();   // park the main thread until Ctrl+C
    }

    /** Non-loopback IPv4 addresses of this machine (the ones other devices can reach). */
    static List<String> lanAddresses() {
        List<String> addresses = new ArrayList<>();
        try {
            for (NetworkInterface iface : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!iface.isUp() || iface.isLoopback() || iface.isVirtual()) {
                    continue;
                }
                for (InetAddress addr : Collections.list(iface.getInetAddresses())) {
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        addresses.add(addr.getHostAddress());
                    }
                }
            }
        } catch (IOException ignored) {
            // Fall through to localhost below.
        }
        if (addresses.isEmpty()) {
            addresses.add("127.0.0.1 (this device only - no LAN address found)");
        }
        return addresses;
    }
}
