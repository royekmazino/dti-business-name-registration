package com.dti.registration.network;

import com.dti.registration.model.Application;
import com.dti.registration.model.Certificate;
import com.dti.registration.model.DTIStaff;
import com.dti.registration.service.ReviewService;
import com.dti.registration.service.ValidationException;

import java.util.List;

/**
 * {@link ReviewService} implementation that talks to a {@code DTIServer} —
 * this is the DTI admin (staff) side of the networking demo: a staff login
 * on another device lists the pending applications and approves/rejects
 * them centrally, so the applicant sees the decision on their own device.
 * The server additionally verifies the caller's role from the session token.
 */
public class RemoteReviewService implements ReviewService {

    private final DTIClient client;

    public RemoteReviewService(DTIClient client) {
        this.client = client;
    }

    @Override
    public Certificate approve(Application application, DTIStaff staff, String approvedName) {
        require(application, staff);
        Request request = new Request(RequestType.APPROVE_APPLICATION)
                .setApplicationId(application.getApplicationId())
                .setApprovedName(approvedName);
        Response response = DTIClient.requireSuccess(client.send(request));
        return (Certificate) response.getPayload();
    }

    @Override
    public void reject(Application application, DTIStaff staff, String reason) {
        require(application, staff);
        Request request = new Request(RequestType.REJECT_APPLICATION)
                .setApplicationId(application.getApplicationId())
                .setReason(reason);
        DTIClient.requireSuccess(client.send(request));
    }

    @SuppressWarnings("unchecked")
    @Override
    public List<Application> getPendingApplications() {
        Response response = DTIClient.requireSuccess(
                client.send(new Request(RequestType.LIST_PENDING_APPLICATIONS)));
        return (List<Application>) response.getPayload();
    }

    @SuppressWarnings("unchecked")
    @Override
    public List<Application> getAllApplications() {
        Response response = DTIClient.requireSuccess(
                client.send(new Request(RequestType.LIST_ALL_APPLICATIONS)));
        return (List<Application>) response.getPayload();
    }

    private void require(Application application, DTIStaff staff) {
        if (application == null) {
            throw new ValidationException("No application was selected.");
        }
        if (staff == null) {
            throw new ValidationException("Only a logged-in DTI staff member can review applications.");
        }
    }
}
