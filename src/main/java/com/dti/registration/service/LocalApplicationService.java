package com.dti.registration.service;

import com.dti.registration.data.AppDatabase;
import com.dti.registration.data.DataStore;
import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.ApplicationStatus;
import com.dti.registration.model.Business;
import com.dti.registration.model.Payment;
import com.dti.registration.model.TerritorialScope;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Single-device implementation of {@link ApplicationService}.
 * The remote counterpart is {@code RemoteApplicationService} in the {@code network} package.
 */
public class LocalApplicationService implements ApplicationService {

    private final DataStore dataStore;
    private final AppDatabase database;

    public LocalApplicationService(DataStore dataStore) {
        if (dataStore == null) {
            throw new IllegalArgumentException("DataStore must not be null.");
        }
        this.dataStore = dataStore;
        this.database = dataStore.getDatabase();
    }

    @Override
    public Application submitApplication(Applicant applicant, Business business, List<String> proposedNames) {
        return submitApplication(applicant, business, proposedNames, LocalDate.now());
    }

    /** Date-explicit overload (for tests). */
    public Application submitApplication(Applicant applicant, Business business,
                                         List<String> proposedNames, LocalDate submissionDate) {
        if (applicant == null) {
            throw new ValidationException("Please log in as an applicant before filing an application.");
        }
        if (business == null) {
            throw new ValidationException("Please choose a business type first.");
        }
        if (submissionDate == null) {
            throw new ValidationException("Submission date is missing.");
        }

        // Rule: only sole proprietorships register with the DTI.
        // Asked polymorphically - no if-else on type names anywhere.
        if (!business.getRegisteringAgency().isDTI()) {
            throw new ValidationException(
                    "A " + business.getBusinessTypeLabel() + " is registered with the "
                            + business.getRegisteringAgency().getCode() + " ("
                            + business.getRegisteringAgency().getFullName()
                            + "), not with the DTI. Please register there instead.");
        }

        // Rule: the owner must be at least 18.
        if (!applicant.isAtLeast18On(submissionDate)) {
            throw new ValidationException(
                    "The business owner must be at least 18 years old to register a business name. "
                            + applicant.getFullName() + " is " + applicant.getAgeOn(submissionDate) + ".");
        }

        // Rule: up to 3 names, none already registered/pending (checked against other applications).
        if (proposedNames == null || proposedNames.isEmpty()) {
            throw new ValidationException("Please enter at least one proposed business name.");
        }
        if (proposedNames.size() > Application.MAX_PROPOSED_NAMES) {
            throw new ValidationException(
                    "You may propose up to " + Application.MAX_PROPOSED_NAMES
                            + " business names only. You entered " + proposedNames.size() + ".");
        }
        for (String name : proposedNames) {
            if (name == null || name.isBlank()) {
                throw new ValidationException("Proposed business names must not be blank.");
            }
            if (isNameAlreadyRegistered(name, null)) {
                throw new ValidationException(
                        "The business name '" + name.trim() + "' is already registered or already "
                                + "pending in another application. Please choose a different name.");
            }
        }

        Application application;
        try {
            application = new Application(applicant, business, proposedNames, submissionDate);
        } catch (IllegalArgumentException e) {
            throw new ValidationException(e.getMessage(), e);
        }
        database.addApplication(application);
        dataStore.save();
        return application;
    }

    @Override
    public boolean isNameAlreadyRegistered(String name, String excludeApplicationId) {
        if (name == null || name.isBlank()) {
            return false;
        }
        String wanted = name.trim();
        for (Application other : database.getApplications()) {
            if (excludeApplicationId != null && excludeApplicationId.equals(other.getApplicationId())) {
                continue;
            }
            if (other.getStatus() == ApplicationStatus.APPROVED
                    && other.getBusiness().getRegisteredBusinessName() != null
                    && other.getBusiness().getRegisteredBusinessName().equalsIgnoreCase(wanted)) {
                return true;
            }
            if (other.getStatus() == ApplicationStatus.PENDING) {
                for (String proposed : other.getProposedNames()) {
                    if (proposed.equalsIgnoreCase(wanted)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    public double calculateRegistrationFee(TerritorialScope scope) {
        if (scope == null) {
            throw new ValidationException("Please choose a territorial scope first.");
        }
        return scope.getFee();
    }

    @Override
    public double calculateTotalWithStampTax(TerritorialScope scope) {
        return calculateRegistrationFee(scope) + Payment.DOCUMENTARY_STAMP_TAX;
    }

    @Override
    public List<Application> getApplicationsForApplicant(Applicant applicant) {
        List<Application> result = new ArrayList<>();
        if (applicant == null) {
            return Collections.unmodifiableList(result);
        }
        for (Application application : database.getApplications()) {
            if (application.getApplicant().getUserId().equals(applicant.getUserId())) {
                result.add(application);
            }
        }
        result.sort((a, b) -> b.getDateSubmitted().compareTo(a.getDateSubmitted()));
        return Collections.unmodifiableList(result);
    }

    @Override
    public List<Application> getAllApplications() {
        return database.getApplications();
    }

    @Override
    public Application findApplicationById(String applicationId) {
        return database.findApplicationById(applicationId);
    }
}
