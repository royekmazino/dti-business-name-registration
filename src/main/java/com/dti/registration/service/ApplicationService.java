package com.dti.registration.service;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.Business;
import com.dti.registration.model.TerritorialScope;

import java.util.List;

/**
 * Application filing operations (interface — local implementation:
 * {@code LocalApplicationService}; remote: {@code RemoteApplicationService}).
 * The UI depends only on this interface.
 */
public interface ApplicationService {

    /**
     * Files a new application (agency, age ≥18, and name-uniqueness rules enforced).
     * @return the saved application (PENDING, unpaid, no reviewer yet)
     * @throws ValidationException with a friendly message per failed rule
     */
    Application submitApplication(Applicant applicant, Business business, List<String> proposedNames);

    /** @return true if the name is approved elsewhere or pending in another application */
    boolean isNameAlreadyRegistered(String name, String excludeApplicationId);

    /** @return the registration fee (without stamp tax) for the scope */
    double calculateRegistrationFee(TerritorialScope scope);

    /** @return registration fee + PHP 30 documentary stamp tax */
    double calculateTotalWithStampTax(TerritorialScope scope);

    /** @return the applicant's applications, newest first (unmodifiable) */
    List<Application> getApplicationsForApplicant(Applicant applicant);

    /** @return every application in the system (unmodifiable) */
    List<Application> getAllApplications();

    /** @return the application with this ID, or {@code null} if none */
    Application findApplicationById(String applicationId);
}
