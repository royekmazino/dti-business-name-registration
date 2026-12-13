package com.dti.registration.model;

/**
 * Abstraction: anything that expires after a period and can be renewed.
 *
 * <p>Implemented by {@link Certificate}. The no-argument methods use today's
 * date; {@code Certificate} also provides {@code LocalDate} overloads so unit
 * tests can check validity for fixed dates instead of depending on today.</p>
 */
public interface Renewable {

    /** @return {@code true} if today is between the issue date and the expiry date (both inclusive) */
    boolean isValid();

    /** @return {@code true} if the certificate expires within the renewal window (or has already expired) */
    boolean isDueForRenewal();

    /**
     * Renews this certificate.
     *
     * @return a NEW certificate valid for 5 years from today — the old one is not modified
     */
    Certificate renew();
}
