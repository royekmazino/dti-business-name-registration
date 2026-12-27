# Networking Mode — Applicant Device ↔ DTI Admin Device

This is the collaboration layer with the Networking subject: the same GUI and the same
business rules, but the data now lives centrally on a server device instead of on each PC.

## Your understanding, checked

- ✅ Applicant registers/submits from their own device → status **Pending** (from submission,
  and it stays Pending after payment until decided).
- ✅ DTI Admin on a separate device views pending applications and approves/rejects them.
- ✅ Two account types: **Applicant** (files/pays/renews) and **DTI Admin** — in this codebase
  the admin account is the existing `DTIStaff` role (`dti_staff` sample account). Only staff
  accounts can list all applications or approve/reject; the **server** enforces this from the
  login session token, not just by hiding buttons in the UI.
- ➕ Clarification: staff can only decide applications that are **already paid**
  (flow: submit → pay → staff review → approve/reject → certificate).

## Topology

```text
Applicant device                SERVER (one device, console app)          Admin device
Java Swing app (remote mode)        DTIServer + Local*Services                Java Swing app (remote mode)
  register / submit / pay  ──TCP Request──►  central AppDatabase  ◄──TCP──  staff login / list / approve
  status / certificate     ◄──Response──    data/dti-data.txt
```

- Transport: TCP sockets, Java-serialized `network/Request` / `network/Response` objects,
  one short connection per request (`network/DTIClient`), thread-per-client server
  (`network/DTIServer`) processing requests one at a time for simplicity.
- Login returns a random session token; every later request carries it. The server resolves
  token → user → role and checks ownership (applicants only touch their own applications).
- The GUI depends on service *interfaces* (`AuthService`, `ApplicationService`,
  `PaymentService`, `ReviewService`): local impls for single-device mode,
  `Remote*Service` impls for network mode. No screen changed between modes.

## How to run the demo

**Device 1 — the server (admin PC or any classroom PC, left running):**

```powershell
cd C:\Users\maria\dti-business-registration-system   # this project folder, on that device
mvn compile
java -cp target/classes com.dti.registration.network.ServerMain 5050
```

It prints its LAN IP (e.g. `192.168.1.59 : 5050`) and owns `data\dti-data.txt` in that folder.
If Windows Firewall asks, allow Java on **private** networks. All devices must be on the
same Wi-Fi/LAN. Stop it with Ctrl+C in that window.

**Devices 2…n — applicants and the admin:**

```powershell
mvn compile exec:java
```

On the login screen: choose **Connect to server (network)**, enter the IP printed by the
server + port `5050`, click **Connect to server**, then Register/Log in as usual.

**Shortcut (IP in code):** edit `src/main/java/com/dti/registration/network/NetworkSettings.java`
and set `SERVER_IP` to the server's IP; with `AUTO_CONNECT = true` the app connects when it starts.
NetBeans steps: see [NETBEANS.md](NETBEANS.md).
Staff log in with `dti_staff` / `Staff123!` on the admin device.

**Single-PC demo:** run the server command in one terminal and `mvn compile exec:java` in another,
connecting to `127.0.0.1:5050` — identical flow.

After the admin decides on another device, the applicant clicks **Refresh** on
*My Applications* (or reopens it from the sidebar) to see the decision; staff click
**Refresh** on the applications list to see newly submitted applications.

⚠️ Don't run the app in *local* mode on the server device against the same
`data\dti-data.txt` while the server is running — the server owns that file in network mode.

## Extending with the Networking subject

The transport is intentionally isolated: `DTIClient.send(...)` (client) and
`DTIServer.handleClient/process(...)` (server) are the only places that touch sockets.
Your networking partners can swap/audit the wire format (e.g. add checksums, timestamps,
or a different serialization) without touching any business rule or screen.
Classroom-LAN demo only: never forward this port to the internet.

## Verified

- `RemoteServicesTest` (6 tests): real server on localhost, separate client objects as
  "devices" — full Pending → paid → approved flow, reject-with-reason visibility,
  server-side role/ownership refusals, SEC redirect remotely, unreachable-server message.
- Separate-process run: `ServerMain` process + independent client process completed the
  same flow over TCP (`REMOTE_SMOKE_ALL_OK`), and the GUI smoke test still passes in local mode.
- Total suite now: **36 tests** (`mvn test`).
