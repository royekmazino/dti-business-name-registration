package com.dti.registration.service;

import com.dti.registration.model.Application;
import com.dti.registration.model.Certificate;
import com.dti.registration.model.DTIStaff;

import java.util.List;

/**
 * DTI staff (admin) review operations (interface — local implementation:
 * {@code LocalReviewService}; remote: {@code RemoteReviewService}).
 * The UI depends only on this interface. On the server, these actions are
 * additionally restricted to users whose role is DTI staff.
 */
public interface ReviewService {

    /**
     * Approves an application and issues its certificate (valid 5 years).
     * @return the newly issued certificate
     * @throws ValidationException if unpaid, already decided, or the name was not proposed
     */
    Certificate approve(Application application, DTIStaff staff, String approvedName);

    /**
     * Rejects an application. The reason is required and shown to the applicant.
     * @throws ValidationException if unpaid, already decided, or the reason is blank
     */
    void reject(Application application, DTIStaff staff, String reason);

    /** @return applications still waiting for a decision, oldest first (unmodifiable) */
    List<Application> getPendingApplications();

    /** @return every application in the system (unmodifiable) */
    List<Application> getAllApplications();
}
