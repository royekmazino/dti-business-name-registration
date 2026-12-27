# DTI Business Name Registration System

A JavaFX desktop application (course project) for registering a **sole proprietorship**
business name with the Philippine Department of Trade and Industry (DTI).

**Status: complete (Phases 1–7).** See `docs/FINAL_GUIDE.md` for the full run/test/defence guide.

## What it does
- **Applicants** register, choose a business type, propose up to 3 business names, pay the simulated
  fee (scope fee + ₱30 documentary stamp tax), track the application,
  view the certificate, and renew it (5-year validity; late renewal +50% of the fee).
- **Partnerships → SEC, Cooperatives → CDA**, decided polymorphically via
  `Business.getRegisteringAgency()` — never by `if-else` on type names.
- **DTI staff** review paid applications and approve (certificate issued) or reject (reason required,
  shown to the applicant).
- Data is saved locally as plain text (`data/dti-data.txt`, BufferedWriter/BufferedReader, created on first run — accounts, applications, payments and certificates survive closing the app). No database.
- **Networking mode (OOP × Networking collaboration):** run `DTIServer` on one device and connect
  applicant/admin devices to it over TCP — submissions on one device appear as Pending for the
  admin on another. See `docs/NETWORKING.md`. Single-device local mode still works as before.

## Tech stack
Java 25+ · JavaFX 21 (built in code, no FXML) · Maven · one external CSS file · JUnit 5

## Build & run
```powershell
mvn javafx:run   # GUI
mvn test         # 36 tests: model + text storage/format + networking
```
Requires JDK 25+ and Maven 3.9+ on PATH. Delete `data/dti-data.txt` to reset all data.

**Apache NetBeans:** File → Open Project → select this folder → press **F6**.
For a two-PC demo, edit the `SERVER_IP` line in `NetworkSettings.java`
(or use the Connect panel on the login screen) — see [docs/NETBEANS.md](docs/NETBEANS.md).

## Sample staff account (seeded on first run)
- Username: `dti_staff`  ·  Password: `Staff123!` (stored only as a salted hash)

## Project layout
- `model` — classes, interfaces, enums (encapsulation/inheritance/abstraction/polymorphism)
- `service` — business rules (auth, applications, payments/renewals, staff review)
- `data` — `AppDatabase` + `DataStore` (plain-text file storage)
- `network` — `NetworkSettings` (IP/port), `DTIServer`/`ServerMain`, `DTIClient`, remote services
- `ui` — `MainApp` navigation, sidebar shell, login/register,
  `applicant/` screens, `staff/` screens, `components/` (badges, step indicator, helpers)

Docs: `docs/PHASE1_DESIGN.md` (final design + fixes vs. the PDF UML) ·
`docs/PHASE2_MODEL.md` · `docs/PHASE3_SERVICES.md` · `docs/NETWORKING.md` (two-device setup) ·
`docs/NETBEANS.md` (NetBeans + code-controlled IP) ·
`docs/FINAL_GUIDE.md` (how to run, manual test script, where each OOP concept lives).

## Credits
- Official DTI logo: Department of Trade and Industry Philippines website (dti.gov.ph), used for this coursework demo.
- Login background: "Stunning Makati City Skyline at Night" by Busalpa Ernest, Pexels (free license) — bundled locally as `src/main/resources/images/login-bg.jpg`.
