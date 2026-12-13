package com.dti.registration.service;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.User;

import java.time.LocalDate;

/**
 * Authentication operations (interface — see {@code LocalAuthService} for the
 * single-device implementation and {@code RemoteAuthService} in the
 * {@code network} package for the client/server implementation).
 *
 * <p>The UI depends on this interface, so it can talk to a local service or
 * to a server on another device without any screen code changing.</p>
 */
public interface AuthService {

    /** Sample staff account seeded on first run (see Phase 1 design doc). */
    String SAMPLE_STAFF_USERNAME = "dti_staff";
    String SAMPLE_STAFF_PASSWORD = "Staff123!";
    String SAMPLE_STAFF_EMPLOYEE_ID = "DTI-STAFF-001";
    String SAMPLE_STAFF_POSITION = "Business Name Registration Staff";

    /** Creates a new applicant account. @throws ValidationException on any rule failure */
    Applicant registerApplicant(String username, String rawPassword,
                                String fullName, String residentialAddress, LocalDate birthDate,
                                String citizenship, String tin);

    /**
     * Verifies credentials.
     * @return the logged-in user (Applicant or DTIStaff)
     * @throws ValidationException with a generic message if the credentials do not match
     */
    User login(String username, String rawPassword);

    /** Logs the given user out (also ends the server session in remote mode). */
    void logout(User user);

    /** @return the user with this username (case-insensitive), or {@code null} */
    User findByUsername(String username);

    boolean isUsernameTaken(String username);
}
