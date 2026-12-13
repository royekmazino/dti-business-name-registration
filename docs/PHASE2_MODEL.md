# Phase 2 — Model Classes and Interfaces (complete)

All files are under `src/main/java/com/dti/registration/` unless noted.
Tests: `src/test/java/com/dti/registration/model/ModelClassesTest.java` (15 tests, all passing).

## Interfaces (abstraction)
| Interface | Methods | Implemented by |
|---|---|---|
| `model/Authenticatable` | `login(String)`, `logout()`, `isLoggedIn()` | `User` |
| `model/Payable` | `computeTotal()`, `processPayment()` | `Payment` |
| `model/Renewable` | `isValid()`, `isDueForRenewal()`, `renew()` | `Certificate` (+ `LocalDate` overloads for tests) |

## Enums (single sources of truth)
- `TerritorialScope` — BARANGAY ₱200 · CITY_OR_MUNICIPALITY ₱500 · REGIONAL ₱1,000 · NATIONAL ₱2,000
- `RegisteringAgency` — DTI / SEC / CDA (code + full name; `isDTI()` helper)
- `ApplicationStatus` — PENDING / APPROVED / REJECTED (badge labels)
- `PaymentPurpose` — INITIAL_REGISTRATION / RENEWAL
- `PaymentMethod` — SIMULATED_CARD / SIMULATED_E_WALLET / CASH_AT_COUNTER

## Classes (encapsulation + inheritance)
- `User` (abstract, Serializable): private final `userId`, `username`, `passwordSalt`, `passwordHash`;
  transient `loggedIn`; abstract `getRoleLabel()`. **No plain-text password, no hash getters.**
- `Applicant extends User`: `fullName`, `residentialAddress`, `birthDate` (LocalDate), `citizenship`, `tin`;
  `isAtLeast18On(LocalDate)` / `getAgeOn(LocalDate)`.
- `DTIStaff extends User`: `employeeId`, `position`.
- `Business` (abstract, Serializable): ONE canonical set — `businessAddress`, `businessActivity`,
  `territorialScope`, `registeredBusinessName` (null until approved, settable exactly once);
  abstract `getRegisteringAgency()` + `getBusinessTypeLabel()`.
- `SoleProprietorship` → DTI · `Partnership` → SEC · `Corporation` → SEC · `Cooperative` → CDA
  (no extra fields in subclasses).
- `Application` (Serializable): `applicationId`, `applicant`, `business`, `proposedNames` (1–3, unique
  case-insensitively, unmodifiable), `dateSubmitted`, `status` (starts PENDING), `reviewer` (null),
  `rejectionReason` (null), `dateDecided` (null), `payments`/`certificates` lists (start empty).
  Decisions only via `approve(staff, approvedName, date)` (name must be one of the proposed names)
  and `reject(staff, reason, date)` (reason required); a decided application cannot be re-decided.
  `addPayment` allows one INITIAL payment plus any number of RENEWAL payments, all for this application.
- `Payment` (Payable): `DOCUMENTARY_STAMP_TAX = 30.0` constant; final fee fields;
  `computeTotal() = baseFee + lateFee + 30`; `processPayment()` simulated, succeeds once, stamps date + reference.
- `Certificate` (Renewable): immutable snapshot, no setters, no transfer method (non-transferable);
  `expiryDate = issueDate.plusYears(5)` computed in constructor; due for renewal within 60 days of expiry;
  `renew(date)` returns a NEW certificate (number changes, 5 new years), original untouched.
- `service/PasswordUtil` — **pulled forward from Phase 3** (only exception): `generateSalt()`,
  `hashPassword(raw, salt)` (SHA-256), `matches(...)` (constant-time). Needed by `User.login()` now.

## How to run / test Phase 2
```powershell
cd C:\Users\maria\dti-business-registration-system
mvn test          # expect: Tests run: 15, Failures: 0  (requires Maven installed, see PHASE1_DESIGN.md §5)
```
No GUI yet — `MainApp` arrives in Phase 4. Phase 2 exit criteria: 15 tests pass, and you can explain
where each OOP concept is in these files. Then say **"next"** for Phase 3 (services + file storage).
