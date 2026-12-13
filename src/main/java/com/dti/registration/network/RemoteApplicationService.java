package com.dti.registration.network;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.Business;
import com.dti.registration.model.Payment;
import com.dti.registration.model.TerritorialScope;
import com.dti.registration.service.ApplicationService;
import com.dti.registration.service.ValidationException;

import java.util.List;

/**
 * {@link ApplicationService} implementation that talks to a {@code DTIServer}.
 * The server identifies the applicant from the session token (not from this
 * client-side object), rebuilds the {@link Business} subclass, and runs the
 * exact same local rules — agency, age ≥18, duplicate names.
 */
public class RemoteApplicationService implements ApplicationService {

    private final DTIClient client;

    public RemoteApplicationService(DTIClient client) {
        this.client = client;
    }

    @Override
    public Application submitApplication(Applicant applicant, Business business, List<String> proposedNames) {
        if (applicant == null) {
            throw new ValidationException("Please log in as an applicant before filing an application.");
        }
        if (business == null) {
            throw new ValidationException("Please choose a business type first.");
        }
        Request request = new Request(RequestType.SUBMIT_APPLICATION)
                .setBusinessKind(BusinessKind.fromBusiness(business))
                .setBusinessAddress(business.getBusinessAddress())
                .setBusinessActivity(business.getBusinessActivity())
                .setTerritorialScope(business.getTerritorialScope())
                .setProposedNames(proposedNames);
        Response response = DTIClient.requireSuccess(client.send(request));
        return (Application) response.getPayload();
    }

    @Override
    public boolean isNameAlreadyRegistered(String name, String excludeApplicationId) {
        Request request = new Request(RequestType.NAME_CHECK)
                .setNameToCheck(name).setExcludeApplicationId(excludeApplicationId);
        Response response = DTIClient.requireSuccess(client.send(request));
        return Boolean.TRUE.equals(response.getPayload());
    }

    // Fee maths needs no server round-trip: same single sources of truth.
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

    @SuppressWarnings("unchecked")
    @Override
    public List<Application> getApplicationsForApplicant(Applicant applicant) {
        Response response = DTIClient.requireSuccess(
                client.send(new Request(RequestType.LIST_MY_APPLICATIONS)));
        return (List<Application>) response.getPayload();
    }

    @SuppressWarnings("unchecked")
    @Override
    public List<Application> getAllApplications() {
        Response response = DTIClient.requireSuccess(
                client.send(new Request(RequestType.LIST_ALL_APPLICATIONS)));
        return (List<Application>) response.getPayload();
    }

    @Override
    public Application findApplicationById(String applicationId) {
        Request request = new Request(RequestType.FIND_APPLICATION).setApplicationId(applicationId);
        Response response = DTIClient.requireSuccess(client.send(request));
        return (Application) response.getPayload();   // may be null
    }
}
