/**
 * Plain data classes only: no UI toolkit, no file I/O.
 *
 * <p>Phase 2 (complete): {@code User}, {@code Applicant}, {@code DTIStaff},
 * {@code Business}, {@code SoleProprietorship}, {@code Partnership},
 * {@code Corporation}, {@code Cooperative}, {@code Application},
 * {@code Payment}, {@code Certificate}, the interfaces
 * {@code Authenticatable}, {@code Payable}, {@code Renewable}, and the enums
 * {@code TerritorialScope}, {@code ApplicationStatus}, {@code RegisteringAgency},
 * {@code PaymentPurpose}, {@code PaymentMethod}.</p>
 *
 * <p>Cross-object rules (duplicate names across applications, saving, staff
 * seeding) belong to the {@code service} and {@code data} packages (Phase 3) —
 * this package only enforces each object's own invariants.</p>
 */
package com.dti.registration.model;
