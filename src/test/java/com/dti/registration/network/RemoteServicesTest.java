package com.dti.registration.network;

import com.dti.registration.data.DataStore;
import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.ApplicationStatus;
import com.dti.registration.model.Business;
import com.dti.registration.model.Certificate;
import com.dti.registration.model.DTIStaff;
import com.dti.registration.model.Partnership;
import com.dti.registration.model.PaymentMethod;
import com.dti.registration.model.SoleProprietorship;
import com.dti.registration.model.TerritorialScope;
import com.dti.registration.service.ApplicationService;
import com.dti.registration.service.AuthService;
import com.dti.registration.service.PaymentService;
import com.dti.registration.service.ReviewService;
import com.dti.registration.service.ValidationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.ServerSocket;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Networking integration tests: a real {@link DTIServer} on localhost plus
 * SEPARATE client objects acting as two devices (applicant device, admin
 * device). Proves the headline flow: applicant submits on one "device"
 * (status Pending) → admin approves on another → applicant sees Approved.
 */
class RemoteServicesTest {

    @TempDir
    Path tempDir;

    private DTIServer server;

    // "Applicant device"
    private DTIClient applicantClient;
    private AuthService applicantAuth;
    private ApplicationService applicantApps;
    private PaymentService applicantPayments;

    // "Admin device" (staff)
    private DTIClient staffClient;
    private AuthService staffAuth;
    private ReviewService staffReview;
    private ApplicationService staffApps;

    @BeforeEach
    void setUp() throws IOException {
        server = new DTIServer(new DataStore(tempDir.resolve("server-data.ser")), 0);
        server.start();
        int port = server.getPort();

        applicantClient = new DTIClient("127.0.0.1", port);
        applicantAuth = new RemoteAuthService(applicantClient);
        applicantApps = new RemoteApplicationService(applicantClient);
        applicantPayments = new RemotePaymentService(applicantClient);

        staffClient = new DTIClient("127.0.0.1", port);
        staffAuth = new RemoteAuthService(staffClient);
        staffReview = new RemoteReviewService(staffClient);
        staffApps = new RemoteApplicationService(staffClient);
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    private Applicant registerAndLoginApplicant(String username) {
        applicantAuth.registerApplicant(username, "Applicant123!", "Maria Clara",
                "123 Rizal St., Manila", LocalDate.of(2000, 1, 1), "Filipino", "123-456-789-000");
        return (Applicant) applicantAuth.login(username, "Applicant123!");
    }

    private DTIStaff loginStaff() {
        return (DTIStaff) staffAuth.login(AuthService.SAMPLE_STAFF_USERNAME, AuthService.SAMPLE_STAFF_PASSWORD);
    }

    private Application submitSoleProp(Applicant applicant, String name) {
        Business business = new SoleProprietorship("456 Mabini St.", "Retail", TerritorialScope.BARANGAY);
        return applicantApps.submitApplication(applicant, business, List.of(name));
    }

    @Test
    void applicantSubmitsPendingThenAdminApprovesFromAnotherDevice() {
        Applicant applicant = registerAndLoginApplicant("maria");

        // Device 1 (applicant): submit -> Pending, unpaid.
        Application submitted = submitSoleProp(applicant, "Maria's Store");
        assertEquals(ApplicationStatus.PENDING, submitted.getStatus());
        assertEquals(false, submitted.isPaid());

        // Device 2 (admin/staff): sees the pending application, but cannot approve before payment.
        DTIStaff staff = loginStaff();
        List<Application> staffView = staffReview.getAllApplications();
        assertEquals(1, staffView.size());
        String applicationId = submitted.getApplicationId();
        assertEquals(applicationId, staffView.get(0).getApplicationId());
        assertThrows(ValidationException.class,
                () -> staffReview.approve(staffView.get(0), staff, "Maria's Store"));

        // Device 1 pays (simulated).
        var payment = applicantPayments.payInitial(submitted, PaymentMethod.SIMULATED_CARD);
        assertEquals(230.0, payment.computeTotal());   // 200 + 30 stamp
        assertNotNull(payment.getReferenceNo());

        // Device 2 approves -> certificate issued centrally.
        Application staffCopy = staffApps.findApplicationById(applicationId);
        Certificate cert = staffReview.approve(staffCopy, staff, "Maria's Store");
        assertEquals(cert.getIssueDate().plusYears(5), cert.getExpiryDate());
        assertTrue(cert.isValidOn(LocalDate.now()));

        // Device 1 re-fetches (fresh list from server) -> Approved + certificate.
        Application fresh = applicantApps.getApplicationsForApplicant(applicant).get(0);
        assertEquals(ApplicationStatus.APPROVED, fresh.getStatus());
        assertEquals("Maria's Store", fresh.getBusiness().getRegisteredBusinessName());
        assertEquals(cert.getCertificateNo(), fresh.getCurrentCertificate().getCertificateNo());
    }

    @Test
    void adminRejectsWithReasonAndApplicantSeesIt() {
        Applicant applicant = registerAndLoginApplicant("maria");
        Application submitted = submitSoleProp(applicant, "Maria's Store");
        applicantPayments.payInitial(submitted, PaymentMethod.SIMULATED_E_WALLET);
        DTIStaff staff = loginStaff();

        Application staffCopy = staffApps.findApplicationById(submitted.getApplicationId());
        staffReview.reject(staffCopy, staff, "Name is too similar to an existing registration.");

        Application fresh = applicantApps.getApplicationsForApplicant(applicant).get(0);
        assertEquals(ApplicationStatus.REJECTED, fresh.getStatus());
        assertEquals("Name is too similar to an existing registration.", fresh.getRejectionReason());
    }

    @Test
    void rolesAreEnforcedOnTheServerNotJustHiddenInTheUi() {
        Applicant applicant = registerAndLoginApplicant("maria");
        Application submitted = submitSoleProp(applicant, "Maria's Store");
        applicantPayments.payInitial(submitted, PaymentMethod.SIMULATED_CARD);
        DTIStaff staff = loginStaff();

        // Applicant tries admin actions -> server refuses (token role check).
        Application applicantCopy = applicantApps.findApplicationById(submitted.getApplicationId());
        ValidationException listError = assertThrows(ValidationException.class,
                applicantApps::getAllApplications);
        assertTrue(listError.getMessage().contains("DTI admin"));
        // (approve needs a DTIStaff object client-side; the server token check is what matters,
        //  verified via list-all above and via staff-only submit below.)

        // Staff tries to file an application as an applicant -> server refuses.
        Applicant dummy = new Applicant("USR-X", "whoever", "c2FsdA==", "aGFzaA==",
                "Dummy", "Addr", LocalDate.of(2000, 1, 1), "Filipino", "111");
        Business business = new SoleProprietorship("Addr", "Retail", TerritorialScope.BARANGAY);
        ValidationException submitError = assertThrows(ValidationException.class,
                () -> staffApps.submitApplication(dummy, business, List.of("Staff Store")));
        assertTrue(submitError.getMessage().contains("applicant"));

        // A second applicant cannot pay someone else's application.
        DTIClient otherClient = new DTIClient("127.0.0.1", server.getPort());
        AuthService otherAuth = new RemoteAuthService(otherClient);
        otherAuth.registerApplicant("jose", "Applicant123!", "Jose Rizal", "Addr",
                LocalDate.of(1999, 1, 1), "Filipino", "222");
        Applicant jose = (Applicant) otherAuth.login("jose", "Applicant123!");
        PaymentService otherPayments = new RemotePaymentService(otherClient);
        // Even *finding* another applicant's application is refused by the server...
        assertThrows(ValidationException.class, () -> {
            Application joseView = new RemoteApplicationService(otherClient)
                    .findApplicationById(submitted.getApplicationId());
            otherPayments.payInitial(joseView, PaymentMethod.SIMULATED_CARD);
        });
        assertEquals("jose", jose.getUsername());
        assertNotNull(staff); // staff login above succeeded on its own device
    }

    @Test
    void partnershipIsRedirectedToSecRemotelyAndNothingIsStored() {
        Applicant applicant = registerAndLoginApplicant("maria");
        Business partnership = new Partnership("Addr", "Trading", TerritorialScope.REGIONAL);
        ValidationException e = assertThrows(ValidationException.class,
                () -> applicantApps.submitApplication(applicant, partnership, List.of("Maria Trading")));
        assertTrue(e.getMessage().contains("SEC"));
        assertTrue(applicantApps.getApplicationsForApplicant(applicant).isEmpty());
    }

    @Test
    void unreachableServerGivesFriendlyError() throws IOException {
        int closedPort;
        try (ServerSocket probe = new ServerSocket(0)) {
            closedPort = probe.getLocalPort();
        }
        DTIClient dead = new DTIClient("127.0.0.1", closedPort);
        ValidationException e = assertThrows(ValidationException.class, dead::ping);
        assertTrue(e.getMessage().contains("Cannot contact the server"));
    }

    @Test
    void wrongPasswordIsRejectedRemotely() {
        registerAndLoginApplicant("maria");
        DTIClient other = new DTIClient("127.0.0.1", server.getPort());
        AuthService otherAuth = new RemoteAuthService(other);
        ValidationException e = assertThrows(ValidationException.class,
                () -> otherAuth.login("maria", "WrongPass123!"));
        assertTrue(e.getMessage().contains("Incorrect username or password"));
    }
}
