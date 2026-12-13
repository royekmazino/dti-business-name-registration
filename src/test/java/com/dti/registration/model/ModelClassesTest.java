package com.dti.registration.model;

import com.dti.registration.service.PasswordUtil;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Phase 2 tests for the model classes only (no services, no GUI).
 * Expanded in Phase 7 (services, storage, UI logic).
 */
class ModelClassesTest {

    // ---------- helpers ----------

    private static Applicant newApplicant(LocalDate birthDate) {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword("Applicant123!", salt);
        return new Applicant("USR-1", "maria", salt, hash,
                "Maria Clara", "123 Rizal St., Manila", birthDate, "Filipino", "123-456-789-000");
    }

    private static DTIStaff newStaff() {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword("Staff123!", salt);
        return new DTIStaff("STF-1", "dti_staff", salt, hash, "DTI-STAFF-001", "Business Name Section");
    }

    private static SoleProprietorship newSoleProp() {
        return new SoleProprietorship("456 Mabini St., Makati", "Retail of sari-sari goods",
                TerritorialScope.BARANGAY);
    }

    // ---------- Polymorphism: registering agency ----------

    @Test
    void eachBusinessTypeReportsItsOwnAgency() {
        assertEquals(RegisteringAgency.DTI, newSoleProp().getRegisteringAgency());
        assertEquals(RegisteringAgency.SEC,
                new Partnership("Addr", "Activity", TerritorialScope.REGIONAL).getRegisteringAgency());
        assertEquals(RegisteringAgency.SEC,
                new Corporation("Addr", "Activity", TerritorialScope.NATIONAL).getRegisteringAgency());
        assertEquals(RegisteringAgency.CDA,
                new Cooperative("Addr", "Activity", TerritorialScope.CITY_OR_MUNICIPALITY).getRegisteringAgency());

        assertTrue(newSoleProp().isRegisteredWithDTI());
        assertFalse(new Partnership("Addr", "Activity", TerritorialScope.REGIONAL).isRegisteredWithDTI());
    }

    @Test
    void territorialScopeFeesMatchTheBrief() {
        assertEquals(200.0, TerritorialScope.BARANGAY.getFee());
        assertEquals(500.0, TerritorialScope.CITY_OR_MUNICIPALITY.getFee());
        assertEquals(1000.0, TerritorialScope.REGIONAL.getFee());
        assertEquals(2000.0, TerritorialScope.NATIONAL.getFee());
    }

    // ---------- Login / password hashing ----------

    @Test
    void loginAcceptsCorrectPasswordAndRejectsWrongOne() {
        Applicant applicant = newApplicant(LocalDate.of(2000, 1, 1));

        assertFalse(applicant.login("wrong-password"));
        assertFalse(applicant.isLoggedIn());

        assertTrue(applicant.login("Applicant123!"));
        assertTrue(applicant.isLoggedIn());

        applicant.logout();
        assertFalse(applicant.isLoggedIn());
    }

    @Test
    void samePasswordHashesDifferentlyWithDifferentSalts() {
        String saltA = PasswordUtil.generateSalt();
        String saltB = PasswordUtil.generateSalt();
        assertNotEquals(PasswordUtil.hashPassword("Secret123!", saltA),
                PasswordUtil.hashPassword("Secret123!", saltB));
        assertTrue(PasswordUtil.matches("Secret123!", saltA,
                PasswordUtil.hashPassword("Secret123!", saltA)));
        assertFalse(PasswordUtil.matches("Secret124!", saltA,
                PasswordUtil.hashPassword("Secret123!", saltA)));
    }

    // ---------- Age rule (>= 18) ----------

    @Test
    void applicantMustBeAtLeast18() {
        Applicant applicant = newApplicant(LocalDate.of(2008, 1, 15));
        assertFalse(applicant.isAtLeast18On(LocalDate.of(2026, 1, 14))); // day before 18th birthday
        assertTrue(applicant.isAtLeast18On(LocalDate.of(2026, 1, 15)));  // exactly 18
        assertEquals(18, applicant.getAgeOn(LocalDate.of(2026, 6, 1)));
    }

    // ---------- Payment ----------

    @Test
    void paymentTotalIsFeePlusStampTax() {
        Payment barangay = new Payment("PAY-1", "APP-1", PaymentPurpose.INITIAL_REGISTRATION,
                TerritorialScope.BARANGAY.getFee(), 0.0, PaymentMethod.SIMULATED_CARD);
        assertEquals(230.0, barangay.computeTotal()); // 200 + 30

        Payment lateRenewal = new Payment("PAY-2", "APP-1", PaymentPurpose.RENEWAL,
                1000.0, 500.0, PaymentMethod.SIMULATED_E_WALLET);
        assertEquals(1530.0, lateRenewal.computeTotal()); // 1000 + 50% late fee + 30 (stamp NOT surcharged)
    }

    @Test
    void paymentCanBeProcessedOnlyOnce() {
        Payment payment = new Payment("APP-1", PaymentPurpose.INITIAL_REGISTRATION,
                500.0, PaymentMethod.SIMULATED_CARD);
        assertNull(payment.getPaymentDate());
        assertNull(payment.getReferenceNo());
        assertFalse(payment.isPaid());

        assertTrue(payment.processPayment(LocalDate.of(2026, 1, 10)));
        assertTrue(payment.isPaid());
        assertEquals(LocalDate.of(2026, 1, 10), payment.getPaymentDate());
        assertTrue(payment.getReferenceNo().startsWith("DTI-PAY-"));

        // Second attempt changes nothing.
        assertFalse(payment.processPayment(LocalDate.of(2026, 1, 11)));
        assertEquals(LocalDate.of(2026, 1, 10), payment.getPaymentDate());
    }

    // ---------- Certificate ----------

    @Test
    void certificateIsValidForFiveYears() {
        Certificate cert = new Certificate("DTI-1", "APP-1", "Maria's Store", "Maria Clara",
                TerritorialScope.BARANGAY, LocalDate.of(2021, 1, 1));
        assertEquals(LocalDate.of(2026, 1, 1), cert.getExpiryDate());
        assertTrue(cert.isValidOn(LocalDate.of(2021, 1, 1)));
        assertTrue(cert.isValidOn(LocalDate.of(2026, 1, 1)));   // expiry day still valid
        assertFalse(cert.isValidOn(LocalDate.of(2026, 1, 2)));
        assertTrue(cert.isExpiredOn(LocalDate.of(2026, 1, 2)));
    }

    @Test
    void certificateDueForRenewalWithin60DaysAndRenewalCreatesNewCertificate() {
        Certificate cert = new Certificate("DTI-1", "APP-1", "Maria's Store", "Maria Clara",
                TerritorialScope.BARANGAY, LocalDate.of(2021, 1, 1)); // expires 2026-01-01

        assertFalse(cert.isDueForRenewalOn(LocalDate.of(2025, 1, 1)));
        assertTrue(cert.isDueForRenewalOn(LocalDate.of(2025, 12, 1)));  // within 60 days
        assertTrue(cert.isDueForRenewalOn(LocalDate.of(2026, 3, 1)));   // late: still due

        Certificate renewed = cert.renew(LocalDate.of(2026, 2, 1));
        assertNotEquals(cert.getCertificateNo(), renewed.getCertificateNo());
        assertEquals(LocalDate.of(2026, 2, 1), renewed.getIssueDate());
        assertEquals(LocalDate.of(2031, 2, 1), renewed.getExpiryDate());
        assertEquals("Maria's Store", renewed.getBusinessName());
        // Original is untouched.
        assertEquals(LocalDate.of(2021, 1, 1), cert.getIssueDate());
    }

    // ---------- Application lifecycle ----------

    @Test
    void newApplicationStartsPendingWithNoReviewerPaymentOrCertificate() {
        Application app = new Application(newApplicant(LocalDate.of(2000, 1, 1)), newSoleProp(),
                List.of("Maria's Store"));

        assertEquals(ApplicationStatus.PENDING, app.getStatus());
        assertNull(app.getReviewer());
        assertNull(app.getRejectionReason());
        assertNull(app.getDateDecided());
        assertTrue(app.getPayments().isEmpty());
        assertTrue(app.getCertificates().isEmpty());
        assertNull(app.getCurrentCertificate());
        assertFalse(app.isPaid());
    }

    @Test
    void proposedNamesAreLimitedToThreeAndMustBeUnique() {
        Applicant applicant = newApplicant(LocalDate.of(2000, 1, 1));

        assertThrows(IllegalArgumentException.class, () -> new Application(applicant, newSoleProp(),
                List.of("One", "Two", "Three", "Four")));
        assertThrows(IllegalArgumentException.class, () -> new Application(applicant, newSoleProp(),
                List.of("Maria's Store", "MARIA'S STORE"))); // duplicate ignoring case
        assertThrows(IllegalArgumentException.class, () -> new Application(applicant, newSoleProp(),
                List.of()));
    }

    @Test
    void approveSetsRegisteredNameAndLocksTheDecision() {
        Applicant applicant = newApplicant(LocalDate.of(2000, 1, 1));
        SoleProprietorship business = newSoleProp();
        Application app = new Application(applicant, business,
                List.of("Maria's Store", "Maria Sari-Sari"));
        DTIStaff staff = newStaff();

        // Approving a name that was not proposed is refused.
        assertThrows(IllegalArgumentException.class,
                () -> app.approve(staff, "Somebody Else's Store", LocalDate.of(2026, 1, 5)));
        assertEquals(ApplicationStatus.PENDING, app.getStatus());

        app.approve(staff, "maria sari-sari", LocalDate.of(2026, 1, 5)); // case-insensitive match
        assertEquals(ApplicationStatus.APPROVED, app.getStatus());
        assertEquals(staff, app.getReviewer());
        assertEquals("Maria Sari-Sari", business.getRegisteredBusinessName()); // applicant's casing kept

        // A decided application cannot be decided again.
        assertThrows(IllegalStateException.class,
                () -> app.approve(staff, "Maria's Store", LocalDate.of(2026, 1, 6)));
        assertThrows(IllegalStateException.class,
                () -> app.reject(staff, "late reason", LocalDate.of(2026, 1, 6)));
    }

    @Test
    void rejectRequiresAReason() {
        Application app = new Application(newApplicant(LocalDate.of(2000, 1, 1)), newSoleProp(),
                List.of("Maria's Store"));
        DTIStaff staff = newStaff();

        assertThrows(IllegalArgumentException.class,
                () -> app.reject(staff, "   ", LocalDate.of(2026, 1, 5)));
        assertEquals(ApplicationStatus.PENDING, app.getStatus());

        app.reject(staff, "Name is too similar to an existing registration.", LocalDate.of(2026, 1, 5));
        assertEquals(ApplicationStatus.REJECTED, app.getStatus());
        assertEquals("Name is too similar to an existing registration.", app.getRejectionReason());
    }

    @Test
    void renewalPaymentDoesNotOverwriteInitialPayment() {
        Application app = new Application("APP-1", newApplicant(LocalDate.of(2000, 1, 1)), newSoleProp(),
                List.of("Maria's Store"), LocalDate.of(2026, 1, 1));

        Payment initial = new Payment("PAY-1", "APP-1", PaymentPurpose.INITIAL_REGISTRATION,
                200.0, 0.0, PaymentMethod.SIMULATED_CARD);
        app.addPayment(initial);

        // A second INITIAL payment is refused...
        assertThrows(IllegalStateException.class, () -> app.addPayment(
                new Payment("PAY-2", "APP-1", PaymentPurpose.INITIAL_REGISTRATION,
                        200.0, 0.0, PaymentMethod.SIMULATED_CARD)));

        // ...but a RENEWAL payment is kept alongside it.
        Payment renewal = new Payment("PAY-3", "APP-1", PaymentPurpose.RENEWAL,
                200.0, 0.0, PaymentMethod.SIMULATED_CARD);
        app.addPayment(renewal);
        assertEquals(2, app.getPayments().size());
        assertEquals(initial, app.getInitialPayment());
        assertEquals(renewal, app.getLatestPayment());

        // A payment belonging to another application is refused.
        assertThrows(IllegalArgumentException.class, () -> app.addPayment(
                new Payment("PAY-9", "APP-OTHER", PaymentPurpose.RENEWAL,
                        200.0, 0.0, PaymentMethod.SIMULATED_CARD)));
    }

    @Test
    void exposedListsCannotBeModifiedFromOutside() {
        Application app = new Application(newApplicant(LocalDate.of(2000, 1, 1)), newSoleProp(),
                List.of("Maria's Store"));
        assertThrows(UnsupportedOperationException.class, () -> app.getProposedNames().add("Sneaky Name"));
        assertThrows(UnsupportedOperationException.class, () -> app.getPayments().add(
                new Payment("PAY-X", app.getApplicationId(), PaymentPurpose.RENEWAL,
                        200.0, 0.0, PaymentMethod.SIMULATED_CARD)));
    }
}
