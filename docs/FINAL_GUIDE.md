# Final Guide — DTI Business Name Registration System

Complete coursework system: Java Swing GUI (classic Metal/Ocean look, built in code),
model/service/data/ui/network packages, local plain-text file storage (BufferedWriter/BufferedReader, no database).

## 1. How to run

Prerequisites: **JDK 25+** and **Maven 3.9+**.
> On this machine Maven 3.9.9 is already installed at `C:\Users\maria\tools\apache-maven-3.9.9`
> (user PATH + `MAVEN_HOME` set). Open a **new** terminal after any PATH change, then verify
> with `mvn -version`. On other machines: install Maven from
> <https://maven.apache.org/download.cgi>, add its `bin` folder to PATH, and verify the same way.

```powershell
cd C:\Users\maria\dti-business-registration-system
mvn compile exec:java   # launches the GUI
mvn test                # runs all 36 JUnit tests (model + services/storage + networking)
```

**Two-device (network) mode:** run the central server on one device
(`mvn compile` then `java -cp target/classes com.dti.registration.network.ServerMain 5050`),
then on applicant/admin devices run the app and choose **Connect to server (network)**
on the login screen. Full instructions: `docs/NETWORKING.md`.

Tips:
- First run creates the text data file `data/dti-data.txt` (plain text you can open in Notepad — BufferedWriter/BufferedReader storage; accounts and applications persist across restarts) and seeds the sample staff account automatically.
- To start completely fresh, close the app and delete `data/dti-data.txt`, then run again.
- JDK 25 may print harmless reflective-access warnings from Maven/Java internals. They are not errors in this project's code.

## 2. Accounts

| Account | Username | Password | Notes |
|---|---|---|---|
| Sample DTI staff (seeded) | `dti_staff` | `Staff123!` | Shown on the login screen as a demo hint; change before any real use |
| Applicant | *(you create one)* | ≥8 chars, at least one letter + one number | Use **Register** on the login screen; personal info captured there is reused on the application form |

## 3. Manual test script (full flow, ~5 minutes)

1. **Register** an applicant with an adult birth date (e.g. 2000-01-01), then **log in**.
2. **New Registration** → choose **Partnership**, fill address/activity/scope → the agency panel turns
   amber and Continue explains: register with the **SEC** instead. No application is created.
3. Choose **Sole Proprietorship**, scope **Barangay**, Continue → propose up to 3 names
   (type an already-used name to see the live "already registered" hint) → **Submit** → confirm.
4. **Payment**: check the breakdown (₱200 + ₱30 stamp = ₱230), pick a method, **Pay** → confirmation
   shows a reference number (simulated). You land on Application Status: **Pending · Paid**.
5. **Log out**, log in as `dti_staff` → **Applications** list → select the row → **Review details**
   → choose the name to approve → **Approve** → confirmation. (Try Reject on a second paid application
   with a typed reason to see the rejected flow.)
6. **Log out**, log back in as the applicant → **My Applications** shows **Approved** →
   **View certificate** (5-year validity, dates, non-transferable note).
7. Try filing the approved name again in a new application → friendly duplicate-name error.
   Try an under-18 account → friendly age error on submit. Fees by scope: Barangay ₱230 total,
   City/Municipality ₱530, Regional ₱1,030, National ₱2,030 (fee + ₱30 stamp tax).

**Renewal note:** a certificate issued today is valid for 5 years, so its **Renew** button correctly
stays disabled ("not due yet") during a normal demo — renewal opens 60 days before expiry.
The renewal logic itself (own payment record, on-time ₱230 vs late ₱330-style totals = fee + 50% late fee
+ ₱30) is covered by automated tests with fixed past dates; see `ServicesAndStorageTest`.

## 4. Where each OOP concept is used (defence pointers)

| Concept | Where | Point at |
|---|---|---|
| **Encapsulation** | All model fields are `private` (+ mostly `final`); validated constructors/setters; lists handed out as unmodifiable copies; no password/hash getters; `Certificate` has no setters at all | `model/User.java:22`, `model/Application.java` (`getPayments`, `getProposedNames`), `model/Certificate.java:21`, `model/Payment.java:26` (fee fields final) |
| **Inheritance** | `Applicant`/`DTIStaff extends User`; `SoleProprietorship`/`Partnership`/`Corporation`/`Cooperative extends Business`; subclasses add NO fields, only behaviour | `model/Business.java:23` (one canonical attribute set), the four subclass files |
| **Abstraction** | Abstract `User` + `Business`; interfaces `Authenticatable`, `Payable`, `Renewable` hide login/payment/renewal mechanics behind small contracts | `model/Authenticatable.java`, `model/Payable.java`, `model/Renewable.java`, `model/Business.java:51` |
| **Polymorphism** | `getRegisteringAgency()` per business type (DTI/SEC/CDA) — UI & services branch on the returned enum, never on type names; `getRoleLabel()` per user type (sidebar); `Payment` behind `Payable` | `model/SoleProprietorship.java:23` (+ siblings), `ui/applicant/BusinessTypeSelectionView.java`, `service/ApplicationService.java`, `model/User.java` |

Rules honoured throughout: only sole proprietorships proceed (SEC/CDA redirect via agency);
≤3 proposed names, duplicates rejected system-wide; owner ≥18 (`model/Applicant.java:64`);
fees ₱200/₱500/₱1,000/₱2,000 + ₱30 stamp (`model/TerritorialScope.java`, `model/Payment.java:32`,
total in `model/Payment.java:78`); submit → pay → staff review → approve/reject-with-reason →
certificate (5 years, non-transferable, late renewal +50% of fee only); simulated payment;
`LocalDate` everywhere; salted-hashed passwords only (`service/PasswordUtil.java`).

## 5. File map

```text
src/main/java/com/dti/registration/
├── model/    19 files: User, Applicant, DTIStaff, Business + 4 types, Application, Payment,
│             Certificate, Authenticatable, Payable, Renewable,
│             TerritorialScope, ApplicationStatus, RegisteringAgency, PaymentPurpose, PaymentMethod
├── service/  AuthService / ApplicationService / PaymentService / ReviewService (interfaces),
│             Local*Service implementations, PasswordUtil, ValidationException
├── network/  DTIServer, ServerMain, DTIClient, Remote*Service implementations,
│             Request, Response, RequestType, BusinessKind   (see docs/NETWORKING.md)
├── data/     AppDatabase, DataStore, DataStorageException
└── ui/       MainApp, Session, LoginFrame (+ LoginFrame.form), MainFrame (+ MainFrame.form), RegisterView
    ├── components/  StatusBadge, StepIndicator, UiHelper
    ├── applicant/   ApplicantDashboardView, BusinessTypeSelectionView, ApplicationFormView,
    │                PaymentView, ApplicationStatusView, CertificatesView, CertificateView, RenewalView
    └── staff/       StaffApplicationsView, StaffReviewView
src/main/resources/images/dti-logo.png  <- DTI logo used in the Swing screens
src/test/java/.../model/ModelClassesTest.java          (15 tests)
src/test/java/.../service/ServicesAndStorageTest.java  (13 tests)
src/test/java/.../network/RemoteServicesTest.java      (6 tests, real sockets, two "devices")
docs/  PHASE1_DESIGN.md · PHASE2_MODEL.md · PHASE3_SERVICES.md · NETWORKING.md · FINAL_GUIDE.md (this file)
```

Design history and every change vs. the PDF UML (canonical `Business` attributes, no duplicated
scope/activity, empty reviewer/payments/certificates on new applications, payment lists for renewals,
`LocalDate`, hashed passwords, added enums) are documented in `docs/PHASE1_DESIGN.md` §1.

## 6. Coursework limitations (say these honestly if asked)

- Password hashing is salted SHA-256 — teachable minimum; production uses bcrypt/Argon2.
- Payments are simulated; staff seed password is for demo only.
- Plain-text file storage suits one machine/demo, not multi-user production (that's what databases are for).
- Renewal due-date behaviour on a fresh certificate is exercised by automated tests, not reachable by waiting 5 years in the demo.
