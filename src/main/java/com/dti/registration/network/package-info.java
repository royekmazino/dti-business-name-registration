/**
 * Client/server networking (collaboration with the Networking subject).
 *
 * <p>Architecture: one {@code DTIServer} process owns the central
 * {@code data/dti-data.ser} database file and runs the local services.
 * Applicant and DTI-admin (staff) devices run the JavaFX app in
 * <b>remote mode</b>: the {@code Remote*Service} classes send {@link Request}
 * objects over TCP (Java serialization on a {@code Socket}) and receive
 * {@link Response} objects. The server checks a per-login session token and
 * the account role on every request, then delegates to the SAME local
 * services the single-device mode uses — all business rules live in one place.</p>
 *
 * <p>Run the server with {@code network.ServerMain} (see {@code docs/NETWORKING.md}).
 * Coursework/demo networking on a trusted classroom LAN only — clients are
 * connected over classroom Wi-Fi/Ethernet; never expose this port to the internet.</p>
 */
package com.dti.registration.network;
