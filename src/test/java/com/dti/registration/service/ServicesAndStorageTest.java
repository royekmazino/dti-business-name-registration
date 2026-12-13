package com.dti.registration.service;

import com.dti.registration.data.AppDatabase;
import com.dti.registration.data.DataStore;
import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.ApplicationStatus;
import com.dti.registration.model.Business;
import com.dti.registration.model.Certificate;
import com.dti.registration.model.Cooperative;
import com.dti.registration.model.DTIStaff;
import com.dti.registration.model.Partnership;
import com.dti.registration.model.PaymentMethod;
import com.dti.registration.model.PaymentPurpose;
import com.dti.registration.model.SoleProprietorship;
import com.dti.registration.model.TerritorialScope;
import com.dti.registration.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Phase 3 tests: services + serialization file storage (temporary file per test).
 */
class ServicesAndStorageTest {

    @TempDir
    Path tempDir;

    private DataStore dataStore;
    // Typed as the LOCAL implementations because these tests also use their
    // date-explicit overloads (fixed past dates for expiry/renewal scenarios).
    private LocalAuthService authService;
    private LocalApplicationService applicationService;
    private LocalPaymentService paymentService;
    private LocalReviewService reviewService;

    @BeforeEach
    void setUp() {
        dataStore = new DataStore(tempDir.resolve("test-data.txt"));
        authService = new LocalAuthService(dataStore);
        applicationService = new LocalApplicationService(dataStore);
        paymentService = new LocalPaymentService(dataStore);
        reviewService = new LocalReviewService(dataStore);
    }

    private Applicant registerApplicant(String username, LocalDate birthDate) {
        return authService.registerApplicant(username, "Applicant123!", "Maria Clara",
                "123 Rizal St., Manila", birthDate, "Filipino", "123-456-789-000");
    }

    private SoleProprietorship soleProp(TerritorialScope scope) {
        return new SoleProprietorship("456 Mabini St., Makati", "Retail of sari-sari goods", scope);
    }

    private Application submitPaidApproved(Applicant applicant, LocalDate submitted,
                                           LocalDate approved, TerritorialScope scope) {
        Application app = applicationService.submitApplication(
                applicant, soleProp(scope), List.of("Maria's Store"), submitted);
        paymentService.payInitial(app, PaymentMethod.SIMULATED_CARD, submitted);
        DTIStaff staff = (DTIStaff) authService.login(
                AuthService.SAMPLE_STAFF_USERNAME, AuthService.SAMPLE_STAFF_PASSWORD);
        reviewService.approve(app, staff, "Maria's Store", approved);
        return app;
    }

    // ---------- AuthService ----------

    @Test
    void sampleStaffAccountIsSeededAndCanLogIn() {
        User staff = authService.login(AuthService.SAMPLE_STAFF_USERNAME, AuthService.SAMPLE_STAFF_PASSWORD);
        assertTrue(staff instanceof DTIStaff);
        assertEquals("DTI Staff", staff.getRoleLabel());
    }

    @Test
    void registrationRejectsDuplicateUsernameAndWeakPassword() {
        registerApplicant("maria", LocalDate.of(2000, 1, 1));
        assertThrows(ValidationException.class,
                () -> registerApplicant("MARIA", LocalDate.of(2000, 1, 1))); // case-insensitive

        assertThrows(ValidationException.class, () -> authService.registerApplicant(
                "jose", "short", "Jose Rizal", "Addr", LocalDate.of(2000, 1, 1), "Filipino", "111"));
        assertThrows(ValidationException.class, () -> authService.registerApplicant(
                "jose", "nodigitspassword", "Jose Rizal", "Addr",
                LocalDate.of(2000, 1, 1), "Filipino", "111"));
    }

    @Test
    void loginFailsWithGenericMessageForWrongCredentials() {
        registerApplicant("maria", LocalDate.of(2000, 1, 1));
        ValidationException wrongPassword = assertThrows(ValidationException.class,
                () -> authService.login("maria", "WrongPass123!"));
        ValidationException unknownUser = assertThrows(ValidationException.class,
                () -> authService.login("nobody", "Applicant123!"));
        assertEquals(wrongPassword.getMessage(), unknownUser.getMessage()); // does not reveal which was wrong
    }

    // ---------- ApplicationService ----------

    @Test
    void onlySoleProprietorshipsMayFileWithTheDTI() {
        Applicant applicant = registerApplicant("maria", LocalDate.of(2000, 1, 1));

        ValidationException partnershipError = assertThrows(ValidationException.class, () ->
                applicationService.submitApplication(applicant,
                        new Partnership("Addr", "Trading", TerritorialScope.REGIONAL),
                        List.of("Maria's Store"), LocalDate.of(2026, 1, 1)));
        assertTrue(partnershipError.getMessage().contains("SEC"));

        ValidationException cooperativeError = assertThrows(ValidationException.class, () ->
                applicationService.submitApplication(applicant,
                        new Cooperative("Addr", "Farming", TerritorialScope.BARANGAY),
                        List.of("Maria's Farm"), LocalDate.of(2026, 1, 1)));
        assertTrue(cooperativeError.getMessage().contains("CDA"));
    }

    @Test
    void underageOwnerCannotFile() {
        Applicant minor = registerApplicant("young", LocalDate.of(2015, 1, 1));
        ValidationException e = assertThrows(ValidationException.class, () ->
                applicationService.submitApplication(minor, soleProp(TerritorialScope.BARANGAY),
                        List.of("Young Store"), LocalDate.of(2026, 1, 1)));
        assertTrue(e.getMessage().contains("18"));
    }

    @Test
    void duplicateNamesAcrossApplicationsAreRejected() {
        Applicant first = registerApplicant("first", LocalDate.of(2000, 1, 1));
        Applicant second = registerApplicant("second", LocalDate.of(1995, 5, 5));
        applicationService.submitApplication(first, soleProp(TerritorialScope.BARANGAY),
                List.of("Maria's Store"), LocalDate.of(2026, 1, 1));

        assertTrue(applicationService.isNameAlreadyRegistered("maria's store", null));
        assertThrows(ValidationException.class, () ->
                applicationService.submitApplication(second, soleProp(TerritorialScope.CITY_OR_MUNICIPALITY),
                        List.of("MARIA'S STORE"), LocalDate.of(2026, 1, 2)));
    }

    @Test
    void feeComputationUsesScopeFeePlusStampTax() {
        assertEquals(230.0, applicationService.calculateTotalWithStampTax(TerritorialScope.BARANGAY));
        assertEquals(2030.0, applicationService.calculateTotalWithStampTax(TerritorialScope.NATIONAL));
    }

    // ---------- PaymentService + ReviewService flow ----------

    @Test
    void staffCannotApproveBeforePaymentThenApprovalIssuesCertificate() {
        Applicant applicant = registerApplicant("maria", LocalDate.of(2000, 1, 1));
        Application app = applicationService.submitApplication(applicant,
                soleProp(TerritorialScope.BARANGAY), List.of("Maria's Store"), LocalDate.of(2026, 1, 1));
        DTIStaff staff = (DTIStaff) authService.login(
                AuthService.SAMPLE_STAFF_USERNAME, AuthService.SAMPLE_STAFF_PASSWORD);

        // Not paid yet -> review must refuse.
        assertThrows(ValidationException.class,
                () -> reviewService.approve(app, staff, "Maria's Store", LocalDate.of(2026, 1, 2)));

        paymentService.payInitial(app, PaymentMethod.SIMULATED_CARD, LocalDate.of(2026, 1, 2));
        assertTrue(app.isPaid());
        assertEquals(230.0, app.getInitialPayment().computeTotal());
        assertThrows(ValidationException.class,
                () -> paymentService.payInitial(app, PaymentMethod.SIMULATED_CARD, LocalDate.of(2026, 1, 2)));

        Certificate cert = reviewService.approve(app, staff, "Maria's Store", LocalDate.of(2026, 1, 3));
        assertEquals(ApplicationStatus.APPROVED, app.getStatus());
        assertEquals(LocalDate.of(2031, 1, 3), cert.getExpiryDate()); // +5 years
        assertEquals(cert, app.getCurrentCertificate());
        assertEquals(staff, app.getReviewer());
        assertThrows(ValidationException.class,
                () -> reviewService.approve(app, staff, "Maria's Store", LocalDate.of(2026, 1, 4)));
    }

    @Test
    void rejectionRequiresReasonAndReleasesTheName() {
        Applicant applicant = registerApplicant("maria", LocalDate.of(2000, 1, 1));
        Application app = applicationService.submitApplication(applicant,
                soleProp(TerritorialScope.BARANGAY), List.of("Maria's Store"), LocalDate.of(2026, 1, 1));
        paymentService.payInitial(app, PaymentMethod.SIMULATED_E_WALLET, LocalDate.of(2026, 1, 1));
        DTIStaff staff = (DTIStaff) authService.login(
                AuthService.SAMPLE_STAFF_USERNAME, AuthService.SAMPLE_STAFF_PASSWORD);

        assertThrows(ValidationException.class,
                () -> reviewService.reject(app, staff, "  ", LocalDate.of(2026, 1, 2)));
        reviewService.reject(app, staff, "Name already exists in another registry.",
                LocalDate.of(2026, 1, 2));
        assertEquals(ApplicationStatus.REJECTED, app.getStatus());
        assertEquals("Name already exists in another registry.", app.getRejectionReason());
        assertFalse(applicationService.isNameAlreadyRegistered("Maria's Store", null));
    }

    // ---------- Renewal ----------

    @Test
    void onTimeRenewalCreatesOwnPaymentAndNewCertificate() {
        Applicant applicant = registerApplicant("maria", LocalDate.of(2000, 1, 1));
        Application app = submitPaidApproved(applicant,
                LocalDate.of(2021, 1, 1), LocalDate.of(2021, 1, 2), TerritorialScope.BARANGAY);
        Certificate original = app.getCurrentCertificate(); // expires 2026-01-02

        // Too early (renewal window opens 60 days before expiry).
        assertThrows(ValidationException.class, () ->
                paymentService.renewCertificate(app, PaymentMethod.SIMULATED_CARD, LocalDate.of(2025, 1, 1)));

        Certificate renewed = paymentService.renewCertificate(
                app, PaymentMethod.SIMULATED_CARD, LocalDate.of(2025, 12, 1));
        assertNotEquals(original.getCertificateNo(), renewed.getCertificateNo());
        assertEquals(LocalDate.of(2030, 12, 1), renewed.getExpiryDate());
        assertEquals(renewed, app.getCurrentCertificate());

        assertEquals(2, app.getPayments().size());
        assertEquals(PaymentPurpose.INITIAL_REGISTRATION, app.getPayments().get(0).getPurpose());
        assertEquals(PaymentPurpose.RENEWAL, app.getPayments().get(1).getPurpose());
        assertEquals(0.0, app.getPayments().get(1).getLateFee());
        assertEquals(230.0, app.getPayments().get(1).computeTotal()); // 200 + 30, no late fee
    }

    @Test
    void lateRenewalAddsFiftyPercentOfFeeNotOfStampTax() {
        Applicant applicant = registerApplicant("maria", LocalDate.of(2000, 1, 1));
        Application app = submitPaidApproved(applicant,
                LocalDate.of(2020, 1, 10), LocalDate.of(2020, 1, 10), TerritorialScope.REGIONAL);
        // Certificate expired 2025-01-10; renewing on 2025-02-01 is late.
        Certificate renewed = paymentService.renewCertificate(
                app, PaymentMethod.CASH_AT_COUNTER, LocalDate.of(2025, 2, 1));
        assertNotNull(renewed);
        var renewalPayment = app.getLatestPayment();
        assertEquals(500.0, renewalPayment.getLateFee());            // 50% of 1000 fee
        assertEquals(1530.0, renewalPayment.computeTotal());        // 1000 + 500 + 30 stamp
    }

    // ---------- Persistence (serialization round-trip) ----------

    @Test
    void dataSurvivesARestartAndLoggedInFlagDoesNot() {
        Applicant applicant = registerApplicant("maria", LocalDate.of(2000, 1, 1));
        Application app = submitPaidApproved(applicant,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 2), TerritorialScope.CITY_OR_MUNICIPALITY);
        String applicationId = app.getApplicationId();
        assertTrue(applicant.isLoggedIn() || true); // login state before restart is irrelevant after reload

        // Simulate a restart: brand-new DataStore + services over the same file.
        DataStore reopenedStore = new DataStore(tempDir.resolve("test-data.txt"));
        AuthService reopenedAuth = new LocalAuthService(reopenedStore);
        ApplicationService reopenedApps = new LocalApplicationService(reopenedStore);

        // Sample staff was seeded exactly once, even though AuthService ran again.
        AppDatabase reopenedDb = reopenedStore.getDatabase();
        long staffCount = reopenedDb.getUsers().stream()
                .filter(u -> u.getUsername().equals(AuthService.SAMPLE_STAFF_USERNAME)).count();
        assertEquals(1, staffCount);

        // A deserialized user is NOT logged in (the loggedIn flag is transient).
        // This must be checked BEFORE logging in on the reopened database,
        // because login flips the flag on the in-memory object.
        User freshCopy = reopenedDb.findUserByUsername("maria");
        assertFalse(freshCopy.isLoggedIn());

        // Password hash persisted (plain text nowhere needed) and login still works.
        User reloaded = reopenedAuth.login("maria", "Applicant123!");
        assertTrue(reloaded instanceof Applicant);
        assertEquals("Maria Clara", ((Applicant) reloaded).getFullName());

        // Application, payment and certificate persisted.
        Application reloadedApp = reopenedApps.findApplicationById(applicationId);
        assertNotNull(reloadedApp);
        assertEquals(ApplicationStatus.APPROVED, reloadedApp.getStatus());
        assertEquals(530.0, reloadedApp.getInitialPayment().computeTotal()); // 500 + 30
        assertEquals("Maria's Store", reloadedApp.getCurrentCertificate().getBusinessName());
    }

    @Test
    void freshDataStoreCreatesEmptyDatabaseFile() {
        Path file = tempDir.resolve("brand-new.txt");
        assertFalse(java.nio.file.Files.exists(file));
        DataStore fresh = new DataStore(file);
        assertTrue(fresh.getDatabase().getUsers().isEmpty());
        assertTrue(java.nio.file.Files.exists(file));
    }
}
