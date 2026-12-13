package com.dti.registration.network;

import com.dti.registration.model.Application;
import com.dti.registration.model.Certificate;
import com.dti.registration.model.Payment;
import com.dti.registration.model.PaymentMethod;
import com.dti.registration.service.PaymentService;
import com.dti.registration.service.ValidationException;

import java.time.LocalDate;

/**
 * {@link PaymentService} implementation that talks to a {@code DTIServer}.
 * Only the application ID and method travel over the network; the server
 * finds the authoritative application, checks ownership from the session
 * token, and records the (simulated) payment centrally.
 */
public class RemotePaymentService implements PaymentService {

    private final DTIClient client;

    public RemotePaymentService(DTIClient client) {
        this.client = client;
    }

    @Override
    public Payment payInitial(Application application, PaymentMethod method) {
        require(application, method);
        Request request = new Request(RequestType.PAY_INITIAL)
                .setApplicationId(application.getApplicationId())
                .setPaymentMethod(method);
        Response response = DTIClient.requireSuccess(client.send(request));
        return (Payment) response.getPayload();
    }

    @Override
    public Certificate renewCertificate(Application application, PaymentMethod method) {
        require(application, method);
        Request request = new Request(RequestType.RENEW_CERTIFICATE)
                .setApplicationId(application.getApplicationId())
                .setPaymentMethod(method);
        Response response = DTIClient.requireSuccess(client.send(request));
        return (Certificate) response.getPayload();
    }

    @Override
    public double calculateLateFee(Certificate certificate, LocalDate renewalDate) {
        // Same formula as the local service (50% of the fee, only if expired) - no round-trip needed.
        if (certificate == null || renewalDate == null) {
            return 0.0;
        }
        return certificate.isExpiredOn(renewalDate)
                ? certificate.getTerritorialScope().getFee() * 0.5
                : 0.0;
    }

    private void require(Application application, PaymentMethod method) {
        if (application == null) {
            throw new ValidationException("No application was selected.");
        }
        if (method == null) {
            throw new ValidationException("Please choose a payment method.");
        }
    }
}
