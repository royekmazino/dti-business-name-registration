package com.dti.registration.service;

import com.dti.registration.data.DataStore;
import com.dti.registration.model.Application;
import com.dti.registration.model.ApplicationStatus;
import com.dti.registration.model.Certificate;
import com.dti.registration.model.Payment;
import com.dti.registration.model.PaymentMethod;
import com.dti.registration.model.PaymentPurpose;

import java.time.LocalDate;

/**
 * Single-device implementation of {@link PaymentService}.
 * The remote counterpart is {@code RemotePaymentService} in the {@code network} package.
 */
public class LocalPaymentService implements PaymentService {

    private final DataStore dataStore;

    public LocalPaymentService(DataStore dataStore) {
        if (dataStore == null) {
            throw new IllegalArgumentException("DataStore must not be null.");
        }
        this.dataStore = dataStore;
    }

    @Override
    public Payment payInitial(Application application, PaymentMethod method) {
        return payInitial(application, method, LocalDate.now());
    }

    /** Date-explicit overload (for tests). */
    public Payment payInitial(Application application, PaymentMethod method, LocalDate paymentDate) {
        requireApplication(application);
        if (method == null) {
            throw new ValidationException("Please choose a payment method.");
        }
        if (paymentDate == null) {
            throw new ValidationException("Payment date is missing.");
        }
        if (application.getStatus() != ApplicationStatus.PENDING) {
            throw new ValidationException(
                    "Only a pending application can be paid. This application is "
                            + application.getStatus().getDisplayName() + ".");
        }
        if (application.getInitialPayment() != null) {
            throw new ValidationException(
                    "This application has already been paid (reference "
                            + application.getInitialPayment().getReferenceNo() + ").");
        }

        double fee = application.getBusiness().getTerritorialScope().getFee();
        Payment payment = new Payment(application.getApplicationId(),
                PaymentPurpose.INITIAL_REGISTRATION, fee, method);
        payment.processPayment(paymentDate);   // simulated
        application.addPayment(payment);
        dataStore.save();
        return payment;
    }

    @Override
    public Certificate renewCertificate(Application application, PaymentMethod method) {
        return renewCertificate(application, method, LocalDate.now());
    }

    /** Date-explicit overload (for tests). */
    public Certificate renewCertificate(Application application, PaymentMethod method, LocalDate renewalDate) {
        requireApplication(application);
        if (method == null) {
            throw new ValidationException("Please choose a payment method.");
        }
        if (renewalDate == null) {
            throw new ValidationException("Renewal date is missing.");
        }
        if (application.getStatus() != ApplicationStatus.APPROVED) {
            throw new ValidationException(
                    "Only an approved registration can be renewed. This application is "
                            + application.getStatus().getDisplayName() + ".");
        }
        Certificate current = application.getCurrentCertificate();
        if (current == null) {
            throw new ValidationException("This application has no certificate to renew yet.");
        }
        if (!current.isDueForRenewalOn(renewalDate)) {
            throw new ValidationException(
                    "Certificate " + current.getCertificateNo() + " is not due for renewal yet. "
                            + "Renewal opens 60 days before its expiry date (" + current.getExpiryDate() + ").");
        }

        double fee = current.getTerritorialScope().getFee();
        double lateFee = current.isExpiredOn(renewalDate) ? fee * 0.5 : 0.0;

        // A renewal gets its OWN payment record - the initial payment stays untouched.
        Payment renewalPayment = new Payment(application.getApplicationId(),
                PaymentPurpose.RENEWAL, fee, lateFee, method);
        renewalPayment.processPayment(renewalDate);   // simulated
        application.addPayment(renewalPayment);

        Certificate renewed = current.renew(renewalDate);
        application.addCertificate(renewed);
        dataStore.save();
        return renewed;
    }

    @Override
    public double calculateLateFee(Certificate certificate, LocalDate renewalDate) {
        if (certificate == null || renewalDate == null) {
            return 0.0;
        }
        return certificate.isExpiredOn(renewalDate)
                ? certificate.getTerritorialScope().getFee() * 0.5
                : 0.0;
    }

    private void requireApplication(Application application) {
        if (application == null) {
            throw new ValidationException("No application was selected.");
        }
    }
}
