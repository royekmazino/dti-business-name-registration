package com.dti.registration.data;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.ApplicationStatus;
import com.dti.registration.model.User;
import com.dti.registration.service.AuthService;
import com.dti.registration.service.LocalAuthService;
import com.dti.registration.service.PasswordUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The text file format: organized v2 blocks, and backward compatibility
 * with a legacy v1 pipe-format file (loaded, then rewritten neatly as v2).
 */
class DataStoreTextFormatTest {

    @TempDir
    Path tempDir;

    private static String saltAndHash(String password) {
        String salt = PasswordUtil.generateSalt();
        return salt + "|" + PasswordUtil.hashPassword(password, salt);
    }

    @Test
    void legacyV1FileLoadsAndIsRewrittenAsOrganizedV2() throws Exception {
        Path file = tempDir.resolve("dti-data.txt");
        String staffCreds = saltAndHash("Staff123!");
        String applicantCreds = saltAndHash("Applicant123!");
        // Hand-written legacy v1: pipe records, \0 = null, \| = a real pipe.
        String v1 = String.join("\n",
                "DTI-DATA-v1",
                "USER|STAFF|USR-S|dti_staff|" + staffCreds + "|DTI-STAFF-001|Business Name Registration Staff",
                "USER|APPLICANT|USR-A|Royeks|" + applicantCreds + "|Mariano Quezon III|Brgy = San \\| Miguel|2000-01-01|Filipino|123-456-789-000",
                "APPLICATION|APP-1|USR-A|SOLE_PROPRIETORSHIP|Brgy = San \\| Miguel|Sari Sari Store|CITY_OR_MUNICIPALITY|2026-12-13|PENDING|\\0|\\0|\\0|\\0|Sari Sari Store",
                "PAYMENT|APP-1|PAY-1|INITIAL_REGISTRATION|500.0|0.0|SIMULATED_CARD|2026-12-13|DTI-PAY-TEST|true",
                "");
        Files.writeString(file, v1, StandardCharsets.UTF_8);

        DataStore store = new DataStore(file);
        AppDatabase db = store.getDatabase();
        assertEquals(2, db.getUsers().size());
        assertEquals(1, db.getApplications().size());

        // Saving rewrites the SAME data in organized v2 blocks.
        store.save();
        String text = Files.readString(file, StandardCharsets.UTF_8);
        assertTrue(text.startsWith("DTI-DATA-v2"), text);
        assertTrue(text.contains("=== USERS ==="), text);
        assertTrue(text.contains("[USER:APPLICANT]"), text);
        // Keys are padded so '=' forms a column; collapse whitespace for these checks.
        String compact = text.replaceAll("\\s+", " ");
        assertTrue(compact.contains("username = Royeks"), compact);
        assertTrue(compact.contains("fullName = Mariano Quezon III"), compact);
        assertTrue(text.contains("[APPLICATION]"), text);
        assertTrue(compact.contains("status = PENDING"), compact);
        assertTrue(compact.contains("reviewerUserId = -"), compact);
        assertTrue(text.contains("  [PAYMENT]"), text);
        assertTrue(compact.contains("referenceNo = DTI-PAY-TEST"), compact);
        assertFalse(text.contains("USER|APPLICANT"), "old pipe format should be gone after save:\n" + text);

        // Reload v2: login still works and special characters round-trip exactly.
        DataStore reopened = new DataStore(file);
        LocalAuthService auth = new LocalAuthService(reopened);
        User loggedIn = auth.login("Royeks", "Applicant123!");
        assertTrue(loggedIn instanceof Applicant);
        assertEquals("Brgy = San | Miguel", ((Applicant) loggedIn).getResidentialAddress());

        Application app = reopened.getDatabase().getApplications().get(0);
        assertEquals(ApplicationStatus.PENDING, app.getStatus());
        assertEquals("Sari Sari Store", app.getProposedNames().get(0));
        assertTrue(app.isPaid());
        assertEquals("DTI-PAY-TEST", app.getInitialPayment().getReferenceNo());

        // Staff was not duplicated by reopening.
        long staffCount = reopened.getDatabase().getUsers().stream()
                .filter(u -> u.getUsername().equals(AuthService.SAMPLE_STAFF_USERNAME)).count();
        assertEquals(1, staffCount);
    }

    @Test
    void v2DistinguishesRealDashFromNull() throws Exception {
        Path file = tempDir.resolve("dash.txt");
        String creds = saltAndHash("Applicant123!");
        // Address is a single dash "-" (a real value), reviewer etc. are null (\0 in v1).
        String v1 = String.join("\n",
                "DTI-DATA-v1",
                "USER|APPLICANT|USR-A|dashuser|" + creds + "|Dash User|-|1990-01-01|Filipino|TIN1",
                "");
        Files.writeString(file, v1, StandardCharsets.UTF_8);

        DataStore store = new DataStore(file);
        Applicant applicant = (Applicant) store.getDatabase().getUsers().get(0);
        assertEquals("-", applicant.getResidentialAddress());

        store.save();
        String text = Files.readString(file, StandardCharsets.UTF_8);
        assertTrue(text.replaceAll("\\s+", " ").contains("residentialAddress = \\-"), text);

        DataStore reopened = new DataStore(file);
        Applicant reloaded = (Applicant) reopened.getDatabase().getUsers().get(0);
        assertEquals("-", reloaded.getResidentialAddress());
    }
}
