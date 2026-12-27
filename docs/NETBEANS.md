# Running the Project in Apache NetBeans

This project stays a normal Maven project — NetBeans opens it directly. No files are
moved or converted to an Ant project.

## 1. Open the project

1. Open **Apache NetBeans**.
2. **File → Open Project…**
3. Select the folder `dti-business-name-registration` (the folder that contains `pom.xml`) → **Open Project**.
4. Wait for NetBeans to finish loading the Maven project. If it asks for a Java platform,
   choose **JDK 25** (the project compiles with `maven.compiler.release` 25).

## 2. Run the app

Press **F6** (or right-click the project → **Run**). The project contains `nbactions.xml`,
which tells NetBeans to run the Maven `compile` and `exec:java` goals.

If F6 ever fails, run it manually: right-click the project → **Run Maven → Goals…** →
type `compile exec:java` → **OK**.

To run the automated tests: right-click the project → **Test**, or run `mvn test` in the terminal
(36 tests).

## 3. Set the IP address in code (demo day)

Open this file in NetBeans:

`src/main/java/com/dti/registration/network/NetworkSettings.java`

```java
public final class NetworkSettings {
    // Type the IP address of the PC running ServerMain here.
    // On the server PC itself, use "127.0.0.1".
    public static final String SERVER_IP = "127.0.0.1";
    public static final int SERVER_PORT = 5050;
    public static final boolean AUTO_CONNECT = true;
}
```

- **Server PC:** leave `SERVER_IP = "127.0.0.1"`.
- **Applicant PC:** change `SERVER_IP` to the IP printed in the server window (for example `"192.168.1.59"`).
  Keep `SERVER_PORT = 5050` unless the server was started with a different port.
- Save the file, then press **F6**. The app connects automatically.

If the server is not running/reachable, the app does not crash: it opens in local mode and
the login screen shows why auto-connect failed. You can start the server and click
**Connect to server** to retry. The manual **Single-device (local)** mode also still works.

## 4. Two-PC demo in NetBeans

**PC A — server + admin app**
1. In NetBeans, right-click `src/main/java/com/dti/registration/network/ServerMain.java`
   → **Run File** (or use a terminal in the project folder:
   `mvn compile` then `java -cp target\classes com.dti.registration.network.ServerMain`).
2. Leave the server output window running. It prints the IP address and port, e.g. `192.168.1.59 : 5050`.
3. Press **F6** in NetBeans to open the app on the same PC (`SERVER_IP = "127.0.0.1"`).
   Log in as admin: `dti_staff` / `Staff123!`.

**PC B — applicant app**
1. In `NetworkSettings.java`, set `SERVER_IP` to PC A's printed IP.
2. Press **F6**. Create an applicant account, submit a registration, and pay.

Back on **PC A**, click **Refresh** in Applications → Review details → Approve.
Back on **PC B**, open **My Applications** → **Refresh** to see **Approved** and the certificate.

Both PCs must be on the same Wi-Fi/LAN (or the same phone hotspot). Allow Java through
Windows Firewall on private networks when prompted. For a single-PC demo, simply run
`ServerMain` and the app on the same computer with `SERVER_IP = "127.0.0.1"`.

Full networking details: [NETWORKING.md](NETWORKING.md).
