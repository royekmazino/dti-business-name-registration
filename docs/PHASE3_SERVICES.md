# Phase 3 — Services and File Storage (complete)

## `data` package (local TEXT file, BufferedWriter/BufferedReader — no database)

> Updated after Phase 3: file storage was changed from Java serialization (`.ser`) to the
> plain-text format below at the group's request (professor-suggested BufferedReader/BufferedWriter
> approach). Behaviour and tests are unchanged; the file is now human-readable in Notepad.
> (Network messages still use serialized Request/Response objects over TCP.)

- `AppDatabase` — in-memory container: `List<User> users`, `List<Application> applications`
  (payments/certificates live inside each `Application`). Unmodifiable-copy getters; lookup helpers.
- `DataStore` — the ONLY class doing file I/O, with `BufferedWriter` (save) and
  `BufferedReader` (load). Default file `data/dti-data.txt` (resolved to the project
  `data` folder, created at runtime, git-ignored).
  One shared instance, created once in `MainApp`: `getDatabase()` loads once and caches,
  `save()` writes the current copy after every mutation. Tests use `new DataStore(tempPath)`.
- `DataStorageException` — friendly runtime exception for unreadable/unwritable files.

## `service` package (business rules; no JavaFX anywhere)
- `PasswordUtil` (from Phase 2) — salted SHA-256.
- `ValidationException` — friendly, user-facing rule violations; UI shows them in alerts.
- `AuthService` — `registerApplicant(...)` (unique username, password ≥8 chars with letter+number,
  salted hash stored), `login(...)` (delegates to `User.login`, generic failure message),
  `logout(...)`, and `seedSampleStaffIfEmpty()` — sample staff `dti_staff` / `Staff123!`, hashed at seed time.
- `ApplicationService` — `submitApplication(...)` checks in order: agency is DTI
  (**polymorphic** `getRegisteringAgency()`, error names the SEC/CDA), owner ≥18 on submission date,
  1–3 names none already registered/pending anywhere (case-insensitive; REJECTED names are released).
  Also `calculateRegistrationFee` / `calculateTotalWithStampTax` (scope fee + ₱30),
  `getApplicationsForApplicant` (newest first), `getAllApplications`, `findApplicationById`.
- `PaymentService` — `payInitial(app, method[, date])` (PENDING + unpaid only);
  `renewCertificate(app, method[, date])` (APPROVED + due only; creates its OWN RENEWAL
  `Payment` — late fee = 50% of fee only if expired — plus a NEW 5-year `Certificate`);
  `calculateLateFee(cert, date)`.
- `ReviewService` — `approve(app, staff, name[, date])` (payment required first; issues the
  5-year certificate) and `reject(app, staff, reason[, date])` (payment required; reason required);
  `getPendingApplications`, `getAllApplications`. The deciding staff member is recorded on the application.

All services share the one `DataStore`/`AppDatabase` passed in from `MainApp`, and every mutating
call saves immediately. Tests: `ServicesAndStorageTest` (13 tests, temp files) covering registration/login,
agency + age + duplicate rules, pay-before-review enforcement, approval issuing a certificate,
rejection releasing the name, on-time vs late renewal fees, and a full serialization restart
(password still verifies, `loggedIn` does not persist, staff seeded exactly once).

Also fixed in Phase 3: two convenience constructors added to the model —
`Application(applicant, business, names, date)` and `Payment(appId, purpose, base, lateFee, method)`
(both generate their IDs; the explicit-ID constructors remain for tests).
