package com.dti.registration.model;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * The business name registration certificate, issued on approval.
 *
 * <p>Implements {@link Renewable}. A certificate is an immutable snapshot:
 * every field is {@code final} and there are deliberately NO setters and
 * NO transfer method — the registration cannot be transferred to another
 * owner (brief rule).</p>
 *
 * <p>Validity: {@code expiryDate = issueDate.plusYears(5)}. The expiry date
 * is computed by the constructor, never passed in, so the 5-year rule
 * cannot be violated by a caller.</p>
 */
public class Certificate implements Renewable, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** A certificate becomes due for renewal this many days before its expiry date. */
    public static final int RENEWAL_WINDOW_DAYS = 60;

    /** How long a registration is valid, in years. Single source of truth. */
    public static final int VALIDITY_YEARS = 5;

    private final String certificateNo;
    private final String applicationId;
    private final String businessName;
    private final String ownerName;
    private final TerritorialScope territorialScope;
    private final LocalDate issueDate;
    private final LocalDate expiryDate;

    /**
     * Full constructor (used by tests and Phase 3 services).
     * The expiry date is always {@code issueDate + 5 years}.
     */
    public Certificate(String certificateNo, String applicationId, String businessName,
                       String ownerName, TerritorialScope territorialScope, LocalDate issueDate) {
        this.certificateNo = requireText(certificateNo, "Certificate number");
        this.applicationId = requireText(applicationId, "Application ID");
        this.businessName = requireText(businessName, "Business name");
        this.ownerName = requireText(ownerName, "Owner name");
        this.territorialScope = Objects.requireNonNull(territorialScope, "Territorial scope must not be null.");
        this.issueDate = Objects.requireNonNull(issueDate, "Issue date must not be null.");
        this.expiryDate = issueDate.plusYears(VALIDITY_YEARS);
    }

    /**
     * Convenience constructor for normal use: generates the certificate number.
     * Phase 3's ReviewService/PaymentService use this when issuing/renewing.
     */
    public Certificate(String applicationId, String businessName, String ownerName,
                       TerritorialScope territorialScope, LocalDate issueDate) {
        this(generateCertificateNo(), applicationId, businessName, ownerName, territorialScope, issueDate);
    }

    // ----- Renewable (no-arg versions use today; LocalDate overloads are for tests) -----

    @Override
    public boolean isValid() {
        return isValidOn(LocalDate.now());
    }

    @Override
    public boolean isDueForRenewal() {
        return isDueForRenewalOn(LocalDate.now());
    }

    /** Renews starting today. See {@link #renew(LocalDate)}. */
    @Override
    public Certificate renew() {
        return renew(LocalDate.now());
    }

    /** @return {@code true} if {@code onDate} is on/after the issue date and on/before the expiry date */
    public boolean isValidOn(LocalDate onDate) {
        Objects.requireNonNull(onDate, "Date to test must not be null.");
        return !onDate.isBefore(issueDate) && !onDate.isAfter(expiryDate);
    }

    /** @return {@code true} if {@code onDate} is after the expiry date */
    public boolean isExpiredOn(LocalDate onDate) {
        Objects.requireNonNull(onDate, "Date to test must not be null.");
        return onDate.isAfter(expiryDate);
    }

    /**
     * @return {@code true} from {@link #RENEWAL_WINDOW_DAYS} days before expiry
     *         onwards (including after expiry — a late renewal is still due)
     */
    public boolean isDueForRenewalOn(LocalDate onDate) {
        Objects.requireNonNull(onDate, "Date to test must not be null.");
        return !onDate.isBefore(expiryDate.minusDays(RENEWAL_WINDOW_DAYS));
    }

    /**
     * Renews this certificate with a NEW certificate valid for 5 years
     * from the renewal date. This certificate is not modified.
     * (Recording the renewal payment is PaymentService's job in Phase 3 —
     * a renewal always needs its own payment record, never a free extension.)
     *
     * @param renewalDate the date the renewed certificate takes effect
     * @return the new certificate, with a new certificate number
     */
    public Certificate renew(LocalDate renewalDate) {
        Objects.requireNonNull(renewalDate, "Renewal date must not be null.");
        if (renewalDate.isBefore(issueDate)) {
            throw new IllegalArgumentException("Renewal date cannot be before the issue date of this certificate.");
        }
        return new Certificate(applicationId, businessName, ownerName, territorialScope, renewalDate);
    }

    // ----- Non-transferable note -----
    // There is intentionally NO transfer method and NO setter for ownerName:
    // a business name registration cannot be transferred to another owner.

    // ----- Getters only (immutable snapshot) -----

    public String getCertificateNo() {
        return certificateNo;
    }

    public String getApplicationId() {
        return applicationId;
    }

    public String getBusinessName() {
        return businessName;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public TerritorialScope getTerritorialScope() {
        return territorialScope;
    }

    public LocalDate getIssueDate() {
        return issueDate;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    @Override
    public String toString() {
        return "Certificate [" + certificateNo + ", " + businessName
                + ", owner=" + ownerName
                + ", valid " + issueDate + " to " + expiryDate + "]";
    }

    private static String generateCertificateNo() {
        return "DTI-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank.");
        }
        return value.trim();
    }
}
