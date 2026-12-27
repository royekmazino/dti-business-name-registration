# Phase 1 — Final Class Design, Folder Structure, and VS Code Setup

> Historical note: this is the Phase 1 design record. File storage was later changed
> from Java serialization to plain text (`data/dti-data.txt`, BufferedWriter/BufferedReader) —
> see `docs/NETWORKING.md` and `docs/PHASE3_SERVICES.md` for the current storage details.

System: **DTI Business Name Registration System** (course project)
Stack: Java 25, JavaFX 21 (code-built UI, no FXML), Maven, Java serialization to a local file (no database).

> Status: design + skeleton only. No business logic, no screens yet.
> Say **"next"** when you are ready for Phase 2 (model classes and interfaces).

---

## 1. Design changes from the PDF diagrams (read this first)

These follow your "fix these gaps" list. Nothing here silently changes a rule.

| # | Change | Why |
|---|--------|-----|
| 1 | **`Business` has ONE canonical attribute set** (address, activity, territorial scope, registered name). The four subclasses add **no fields** — they only override methods. | Fixes "attributes differ between the two diagrams." Subclasses differing only in behaviour is cleaner inheritance for students to explain. |
| 2 | **Territorial scope + business activity live only in `Business`** — not duplicated in `Application`. | One source of truth for fee computation (fee comes from `business.getTerritorialScope()`). |
| 3 | **Proposed names (1–3) live in `Application`, not in `Business`** | The name is only *proposed* until staff approve it. `Business.registeredBusinessName` stays `null` until approval picks one proposed name. |
| 4 | **`reviewer`, `payments`, `certificates`, `status` start empty/null on a new application** (`PENDING`, reviewer = `null`, empty payment/certificate lists). | Fixes "a new application has no reviewer, payment or certificate yet." |
| 5 | **`Application.payments` is a `List<Payment>`**, not a single payment | A renewal **needs its own payment record** and must not overwrite the initial payment. Same reason certificates are a list; the *current* certificate is the last one. |
| 6 | **`LocalDate` everywhere** instead of `java.util.Date` | Type-safe, no time-zone/millis bugs; `plusYears(5)`, `Period.between(...)` read clearly when defending. |
| 7 | **No plain-text passwords.** `User` stores only `passwordSalt` + `passwordHash` (salted SHA-256, Base64). There is no password getter. | Required fix. Note for defence: real systems use bcrypt/Argon2; salted SHA-256 is the teachable minimum here. |
| 8 | **Added enums** `ApplicationStatus`, `RegisteringAgency`, `PaymentPurpose`, `PaymentMethod` | `PENDING/APPROVED/REJECTED` drive the status badges; `RegisteringAgency` lets the UI ask "DTI or not?" polymorphically instead of `if-else` on type names (your rule). |
| 9 | **`getRegisteringAgency()` returns the `RegisteringAgency` enum** (`DTI`/`SEC`/`CDA`), not a raw string | Typo-proof; UI maps the enum to the full agency name. Still polymorphic per business subclass. |
| 10 | **Interface methods take the data they need**: `Authenticatable.login(String password)`, `Payable.processPayment()`, `Renewable.isValid()`, `isDueForRenewal()`, `renew()` — plus `LocalDate` overloads on `Certificate` for testing | A no-argument `login()` cannot verify anything. Overloads let unit tests use fixed dates instead of depending on today. |
| 11 | **Sample staff account is seeded at first run** (hashed, never stored in plain text): username `dti_staff`, password `Staff123!` | Required "one sample staff account." Change it before any real deployment. |

### Rules encoded in this design
- Only `SoleProprietorship.getRegisteringAgency()` returns `DTI`. Partnership/Corporation → `SEC`, Cooperative → `CDA`. The UI/service branch on the **agency enum**, never on class/type names.
- Up to 3 proposed names; a name already in the system (approved certificate name, or another pending application — case-insensitive) is rejected by `ApplicationService` in Phase 3.
- Owner must be ≥ 18 on the application date (`Applicant.isAtLeast18On(...)` / service check with `Period`).
- Fees: Barangay ₱200 · City/Municipality ₱500 · Regional ₱1,000 · National ₱2,000, **plus ₱30 documentary stamp tax on every payment** (`Payment.DOCUMENTARY_STAMP_TAX`). Assumption, flagged for your group to confirm: the ₱30 also applies to a renewal payment. It lives in one constant, so changing it is a one-line edit.
- Flow state machine: `PENDING` (unpaid → paid, still `PENDING` until staff decide) → `APPROVED` (certificate issued) or `REJECTED` (reason required).
- Certificate valid 5 years: `expiryDate = issueDate.plusYears(5)`; **non-transferable** — no transfer method, owner name is immutable. Late renewal (after expiry) adds 50% of the **registration fee only** (not the stamp tax): `renewalTotal = fee × 1.5 + ₱30`.
- Payment is simulated: `Payment.processPayment()` always succeeds for a valid unpaid payment and stamps a reference number.

---

## 2. Final class design

### 2.1 Interfaces (`model` package)

```text
Authenticatable            Payable                     Renewable
---------------------      ---------------------       ---------------------
boolean login(String pw)   double computeTotal()       boolean isValid()
void logout()              boolean processPayment()    boolean isDueForRenewal()
boolean isLoggedIn()                                   Certificate renew()
```

### 2.2 Enums (`model` package)

| Enum | Constants (each with display label) |
|------|-------------------------------------|
| `TerritorialScope` | `BARANGAY(200)`, `CITY_OR_MUNICIPALITY(500)`, `REGIONAL(1000)`, `NATIONAL(2000)` — field `fee`, `getFee()`, `getDisplayName()` |
| `ApplicationStatus` | `PENDING`, `APPROVED`, `REJECTED` (badge labels) |
| `RegisteringAgency` | `DTI` "Department of Trade and Industry", `SEC` "Securities and Exchange Commission", `CDA` "Cooperative Development Authority" |
| `PaymentPurpose` | `INITIAL_REGISTRATION`, `RENEWAL` |
| `PaymentMethod` | `SIMULATED_CARD`, `SIMULATED_E_WALLET`, `CASH_AT_COUNTER` |

### 2.3 Classes (`model` package) — fields and key methods

**`User`** (abstract, `implements Authenticatable, Serializable`)
`userId`, `username`, `passwordSalt`, `passwordHash` (Base64 strings, private/protected);
transient `loggedIn` flag (never serialized — a saved file must not remember "logged in").
Methods: `login(password)` (verifies via `PasswordUtil.matches(...)`), `logout()`, `isLoggedIn()`,
abstract `getRoleLabel()` → `"Applicant"` / `"DTI Staff"` (polymorphism in the sidebar).

**`Applicant extends User`**
`fullName`, `residentialAddress`, `birthDate` (`LocalDate`), `citizenship`, `tin`.
Methods: `isAtLeast18On(LocalDate)`, age helper; getters (no password data anywhere near this class).

**`DTIStaff extends User`**
`employeeId`, `position`. Identity only — approve/reject actions live in `ReviewService` (Phase 3),
which records *which* staff member decided (`Application.reviewer`).

**`Business`** (abstract, `Serializable`) — the single canonical attribute set
`businessAddress`, `businessActivity`, `territorialScope`, `registeredBusinessName` (`null` until approved).
Methods: abstract `RegisteringAgency getRegisteringAgency()`, abstract `String getBusinessTypeLabel()`;
validated getters/setters (null/blank rejected in constructors and setters).

**`SoleProprietorship extends Business`** → agency `DTI`, label "Sole Proprietorship"
**`Partnership extends Business`** → agency `SEC`, label "Partnership"
**`Corporation extends Business`** → agency `SEC`, label "Corporation"
**`Cooperative extends Business`** → agency `CDA`, label "Cooperative"
(No extra fields in any subclass — see change #1.)

**`Application`** (`Serializable`)
`applicationId`, `applicant` (the `Applicant`), `business` (a `Business`, polymorphic),
`proposedNames` (`List<String>`, unmodifiable copy, 1–3 entries),
`dateSubmitted` (`LocalDate`), `status` (`ApplicationStatus`, starts `PENDING`),
`rejectionReason` (`null` until rejected), `reviewer` (`DTIStaff`, `null` until reviewed),
`dateDecided` (`LocalDate`, `null` until decided),
`payments` (`List<Payment>`, starts empty), `certificates` (`List<Certificate>`, starts empty).
Methods: getters; `getLatestPayment()` / `getCurrentCertificate()` (last element or `null`);
`addPayment(...)`, `addCertificate(...)`; lists are never exposed mutably (encapsulation).

**`Payment`** (`implements Payable, Serializable`)
Constant `DOCUMENTARY_STAMP_TAX = 30.0`.
`paymentId`, `applicationId`, `purpose`, `baseFee`, `lateFee` (0 unless late renewal),
`paymentDate` (`LocalDate`, `null` until paid), `method`, `referenceNo`, `paid` (boolean).
`computeTotal()` → `baseFee + lateFee + DOCUMENTARY_STAMP_TAX`.
`processPayment()` → simulated: once only; sets `paid`, date, reference number; returns success.

**`Certificate`** (`implements Renewable, Serializable`) — immutable snapshot, no setters
`certificateNo`, `applicationId`, `businessName`, `ownerName`, `territorialScope`,
`issueDate`, `expiryDate` (computed `issueDate.plusYears(5)`).
`isValid()` / `isDueForRenewal()` (due = expiry within 60 days, or already expired) / `renew()`
returns a **new** Certificate starting on the renewal date. `LocalDate` overloads for testing.
Non-transferable: owner is fixed at issuance; there is deliberately no transfer method.

### 2.4 Relationships

```text
Authenticatable <|--- User <|-- Applicant
                       ^  |
                       |  +--- DTIStaff
                       |
Serializable (all model classes)

Business <|-- SoleProprietorship   (agency = DTI)
         <|-- Partnership          (agency = SEC)
         <|-- Corporation          (agency = SEC)
         <|-- Cooperative          (agency = CDA)

Applicant 1 ----< Application 1 ----> Business (exactly one; DTI ones only proceed)
Application 1 ----< Payment (0..n)          Application 1 ----< Certificate (0..n)
Application * ----> DTIStaff reviewer (0..1, null until reviewed)
Application * ----> TerritorialScope (via its Business)
Payment implements Payable · Certificate implements Renewable
```

Every model class implements `Serializable` with `serialVersionUID = 1L` (Phase 3 storage).
Only `User.loggedIn` is `transient`.

---

## 3. Packages, services, storage, and screens (final plan)

```text
com.dti.registration
├── model/     User, Applicant, DTIStaff, Business + 4 subclasses, Application,
│              Payment, Certificate, 3 interfaces, 5 enums          (Phase 2)
├── service/   AuthService, ApplicationService, PaymentService, ReviewService,
│              PasswordUtil, ValidationException                      (Phase 3)
├── data/      AppDatabase (serializable container), DataStore       (Phase 3)
└── ui/
    ├── MainApp                       entry point, stage + stylesheet (Phase 4)
    ├── LoginView, RegisterView                                       (Phase 4)
    ├── MainLayout (sidebar shell)                                    (Phase 4)
    ├── Session (currently logged-in user)                            (Phase 4)
    ├── applicant/  Dashboard, BusinessTypeSelection, ApplicationForm,
    │               Payment, ApplicationStatus, CertificateView, Renewal (Phase 5)
    ├── staff/      StaffApplicationsView, StaffReviewView            (Phase 6)
    └── components/ StatusBadge, StepIndicator, FormHelpers           (Phase 7)
```

**Services** (Phase 3 preview — signatures fixed now so Phases 4–6 click together):
`AuthService.registerApplicant(...)`, `.login(username, password) → User`, `.logout(user)`, `.seedSampleStaffIfEmpty()`
· `ApplicationService.submitApplication(...)` (age ≥ 18, 1–3 unique non-duplicate names, fee via scope) ·
`PaymentService.payInitial(app, method)`, `.renewCertificate(app, method)` (own renewal `Payment` + late-fee rule) ·
`ReviewService.approve(app, staff)` (issues certificate), `.reject(app, staff, reason)` (reason required).
User-facing failures throw `ValidationException` with a friendly message; the UI shows it in an alert. No service touches JavaFX.

**Storage** (Phase 3 preview): `DataStore` loads/saves one `AppDatabase { List<User> users; List<Application> applications }`
with `ObjectOutputStream` to `data/dti-data.ser` (project working directory, created at runtime, git-ignored).
Every mutating service call saves immediately — simple and safe for a coursework demo.

**OOP concepts** (full explanation in Phase 7): encapsulation (private fields, validated setters, unmodifiable lists),
inheritance (`Applicant`/`DTIStaff` ← `User`; four businesses ← `Business`), abstraction (abstract `User`/`Business` +
3 interfaces), polymorphism (`getRegisteringAgency()`, `getRoleLabel()`, `computeTotal()`/`processPayment()` via `Payable`).

---

## 4. Folder structure created in Phase 1

```text
dti-business-registration-system/
├── pom.xml                        Maven build (Java 25, JavaFX 21.0.2, JUnit 5; javafx-maven-plugin)
├── README.md                      Project overview + how to run (updated each phase)
├── .gitignore
├── .vscode/                       settings.json · extensions.json · launch.json
├── docs/
│   └── PHASE1_DESIGN.md           ← this file
├── data/
│   └── .gitkeep                   runtime dti-data.ser goes here (git-ignored)
└── src/
    ├── main/
    │   ├── java/com/dti/registration/
    │   │   ├── model/package-info.java
    │   │   ├── service/package-info.java
    │   │   ├── data/package-info.java
    │   │   └── ui/package-info.java
    │   └── resources/css/styles.css   (complete stylesheet arrives in Phase 7)
    └── test/java/com/dti/registration/  (created with tests in Phase 7)
```

## 5. VS Code setup

1. Install JDK 25+ (this machine has Temurin/OpenJDK 25; the build targets release 25).
2. Install Maven 3.9+ and put its `bin` folder on PATH — **verified missing on this machine** (`mvn` not recognized).
   Alternative: VS Code's *Extension Pack for Java* + *Maven for Java* extensions (recommended in `.vscode/extensions.json`),
   then reload the window so `.vscode/settings.json` applies and the project imports as a Maven project.
3. Open the folder: `code "C:\Users\maria\dti-business-registration-system"`
   (or File → Open Folder). Accept the Java/Maven import prompts.
4. Primary run command (from Phase 4 onward): `mvn javafx:run` in the VS Code terminal.

## 6. How to run and test Phase 1

Phase 1 has no screens yet, so "no GUI" is expected — verify the skeleton instead:

```powershell
cd C:\Users\maria\dti-business-registration-system
mvn -version     # must show Maven 3.9+ and JDK 25+ (install Maven first if missing)
mvn validate     # expect BUILD SUCCESS - proves pom.xml is valid
```

In VS Code: open `pom.xml` (no errors), confirm the four `package-info.java` files sit under
`model / service / data / ui`, and read this design doc. `mvn javafx:run` will fail until Phase 4
because `MainApp` does not exist yet — that is planned, not a bug.

**Exit criteria for Phase 1:** you can open the project, `mvn validate` succeeds, and you agree with
§1 (especially: proposed names in `Application`, payment/certificate **lists**, ₱30 on renewals, sample staff credentials).
Then say **"next"** for Phase 2.
