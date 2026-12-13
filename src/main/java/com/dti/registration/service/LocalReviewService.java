package com.dti.registration.service;

import com.dti.registration.data.AppDatabase;
import com.dti.registration.data.DataStore;
import com.dti.registration.model.Application;
import com.dti.registration.model.ApplicationStatus;
import com.dti.registration.model.Certificate;
import com.dti.registration.model.DTIStaff;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Single-device implementation of {@link ReviewService}.
 * The remote counterpart is {@code RemoteReviewService} in the {@code network} package.
 */
public class LocalReviewService implements ReviewService {

    private final DataStore dataStore;
    private final AppDatabase database;

    public LocalReviewService(DataStore dataStore) {
        if (dataStore == null) {
            throw new IllegalArgumentException("DataStore must not be null.");
        }
        this.dataStore = dataStore;
        this.database = dataStore.getDatabase();
    }

    @Override
    public Certificate approve(Application application, DTIStaff staff, String approvedName) {
        return approve(application, staff, approvedName, LocalDate.now());
    }

    /** Date-explicit overload (for tests). */
    public Certificate approve(Application application, DTIStaff staff, String approvedName, LocalDate decisionDate) {
        requireDecidable(application, staff);
        try {
            application.approve(staff, approvedName, decisionDate);
        } catch (IllegalArgumentException | IllegalStateException e) {
            throw new ValidationException(e.getMessage(), e);
        }
        Certificate certificate = new Certificate(
                application.getApplicationId(),
                application.getBusiness().getRegisteredBusinessName(),
                application.getApplicant().getFullName(),
                application.getBusiness().getTerritorialScope(),
                decisionDate);
        application.addCertificate(certificate);
        dataStore.save();
        return certificate;
    }

    @Override
    public void reject(Application application, DTIStaff staff, String reason) {
        reject(application, staff, reason, LocalDate.now());
    }

    /** Date-explicit overload (for tests). */
    public void reject(Application application, DTIStaff staff, String reason, LocalDate decisionDate) {
        requireDecidable(application, staff);
        try {
            application.reject(staff, reason, decisionDate);
        } catch (IllegalArgumentException | IllegalStateException e) {
            throw new ValidationException(e.getMessage(), e);
        }
        dataStore.save();
    }

    private void requireDecidable(Application application, DTIStaff staff) {
        if (application == null) {
            throw new ValidationException("No application was selected.");
        }
        if (staff == null) {
            throw new ValidationException("Only a logged-in DTI staff member can review applications.");
        }
        if (!application.isPaid()) {
            throw new ValidationException(
                    "This application cannot be reviewed yet: the applicant has not paid the registration fee.");
        }
    }

    @Override
    public List<Application> getPendingApplications() {
        List<Application> result = new ArrayList<>();
        for (Application application : database.getApplications()) {
            if (application.getStatus() == ApplicationStatus.PENDING) {
                result.add(application);
            }
        }
        result.sort((a, b) -> a.getDateSubmitted().compareTo(b.getDateSubmitted()));
        return Collections.unmodifiableList(result);
    }

    @Override
    public List<Application> getAllApplications() {
        return database.getApplications();
    }
}
