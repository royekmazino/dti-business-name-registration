package com.dti.registration.service;

import com.dti.registration.model.Application;
import com.dti.registration.model.Certificate;
import com.dti.registration.model.Payment;
import com.dti.registration.model.PaymentMethod;

import java.time.LocalDate;

/**
 * Payment and renewal operations (interface — local implementation:
 * {@code LocalPaymentService}; remote: {@code RemotePaymentService}).
 * The UI depends only on this interface. Payment is simulated.
 */
public interface PaymentService {

    /** Pays the initial fee for a pending application, recorded today. */
    Payment payInitial(Application application, PaymentMethod method);

    /** Renews the current certificate today, with its own renewal payment. */
    Certificate renewCertificate(Application application, PaymentMethod method);

    /** @return the late fee that WOULD apply to a renewal of this certificate on the given date */
    double calculateLateFee(Certificate certificate, LocalDate renewalDate);
}
