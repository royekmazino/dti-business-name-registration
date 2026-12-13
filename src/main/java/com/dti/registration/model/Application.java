package com.dti.registration.model;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * One request to register a business name.
 *
 * <p>Lifecycle (state machine):</p>
 * <pre>
 *   new ──► PENDING ──approve(staff, name)──► APPROVED   (certificate issued, Phase 3)
 *              │
 *              └──reject(staff, reason)───► REJECTED   (reason required)
 * </pre>
 *
 * <p>Phase 1 fixes embodied here:</p>
 * <ul>
 *   <li>A new application has NO reviewer, payment, certificate or decision date yet.</li>
 *   <li>Territorial scope / business activity are NOT duplicated here —
 *       they live in the {@link Business} (fix #2).</li>
 *   <li>Payments and certificates are LISTS (fix #5), so a renewal payment
 *       never overwrites the initial payment. The "current" certificate /
 *       "latest" payment is simply the last element.</li>
 *   <li>The proposed names (1–3) live here because the name is only
 *       <em>proposed</em> until staff approve one of them (fix #3).</li>
 * </ul>
 *
 * <p>Encapsulation: internal lists are never handed out mutably —
 * getters return unmodifiable copies. Status changes only through
 * {@link #approve} / {@link #reject}, which enforce the rules.</p>
 */
public class Application implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** Maximum number of proposed business names allowed by the brief. */
    public static final int MAX_PROPOSED_NAMES = 3;

    private final String applicationId;
    private final Applicant applicant;
    private final Business business;
    private final List<String> proposedNames;   // unmodifiable, 1..3, distinct (case-insensitive)
    private final LocalDate dateSubmitted;

    private ApplicationStatus status;          // starts PENDING
    private DTIStaff reviewer;                 // null until staff review it
    private String rejectionReason;            // null unless REJECTED
    private LocalDate dateDecided;             // null until APPROVED/REJECTED

    private final List<Payment> payments = new ArrayList<>();        // starts empty
    private final List<Certificate> certificates = new ArrayList<>(); // starts empty

    /**
     * Full constructor (used by tests; Phase 3's ApplicationService uses the
     * convenience constructor below).
     *
     * @throws IllegalArgumentException if proposedNames is empty, has more
     *         than {@link #MAX_PROPOSED_NAMES} entries, contains a blank, or
     *         contains duplicates (ignoring case)
     */
    public Application(String applicationId, Applicant applicant, Business business,
                       List<String> proposedNames, LocalDate dateSubmitted) {
        this.applicationId = requireText(applicationId, "Application ID");
        this.applicant = Objects.requireNonNull(applicant, "Applicant must not be null.");
        this.business = Objects.requireNonNull(business, "Business must not be null.");
        this.proposedNames = validateProposedNames(proposedNames);
        this.dateSubmitted = Objects.requireNonNull(dateSubmitted, "Date submitted must not be null.");
        this.status = ApplicationStatus.PENDING;
        // reviewer, rejectionReason, dateDecided intentionally stay null:
        // a new application has not been reviewed, paid for, or decided yet.
    }

    /** Convenience constructor: generates the application ID, uses today's date. */
    public Application(Applicant applicant, Business business, List<String> proposedNames) {
        this(generateApplicationId(), applicant, business, proposedNames, LocalDate.now());
    }

    /** Convenience constructor: generates the application ID, uses the given submission date (tests/services). */
    public Application(Applicant applicant, Business business, List<String> proposedNames, LocalDate dateSubmitted) {
        this(generateApplicationId(), applicant, business, proposedNames, dateSubmitted);
    }

    // ----- Staff decision (state transitions) -----

    /**
     * Approves this application: records the reviewer and date, and sets the
     * approved name on the business. Issuing the {@link Certificate} and
     * saving are ReviewService's job (Phase 3), because they need the data layer.
     *
     * @param reviewer            the DTI staff member approving
     * @param approvedBusinessName must be one of {@link #getProposedNames()} (case-insensitive match)
     * @param decisionDate        the approval date
     * @throws IllegalStateException    if the application was already decided
     * @throws IllegalArgumentException if the name is not one of the proposed names
     */
    public void approve(DTIStaff reviewer, String approvedBusinessName, LocalDate decisionDate) {
        requireStillPending("approve");
        Objects.requireNonNull(reviewer, "Reviewer must not be null.");
        requireText(approvedBusinessName, "Approved business name");
        Objects.requireNonNull(decisionDate, "Decision date must not be null.");

        String matchedName = null;
        for (String proposed : proposedNames) {
            if (proposed.equalsIgnoreCase(approvedBusinessName.trim())) {
                matchedName = proposed;   // keep the applicant's original spelling/casing
                break;
            }
        }
        if (matchedName == null) {
            throw new IllegalArgumentException(
                    "Approved name '" + approvedBusinessName + "' is not one of the proposed names: " + proposedNames);
        }

        this.status = ApplicationStatus.APPROVED;
        this.reviewer = reviewer;
        this.dateDecided = decisionDate;
        this.business.setRegisteredBusinessName(matchedName);
    }

    /**
     * Rejects this application. A reason is REQUIRED (brief rule) and is
     * shown to the applicant in Phase 5.
     *
     * @throws IllegalStateException    if the application was already decided
     * @throws IllegalArgumentException if the reason is blank
     */
    public void reject(DTIStaff reviewer, String reason, LocalDate decisionDate) {
        requireStillPending("reject");
        Objects.requireNonNull(reviewer, "Reviewer must not be null.");
        this.rejectionReason = requireText(reason, "Rejection reason");
        Objects.requireNonNull(decisionDate, "Decision date must not be null.");

        this.status = ApplicationStatus.REJECTED;
        this.reviewer = reviewer;
        this.dateDecided = decisionDate;
    }

    private void requireStillPending(String action) {
        if (status != ApplicationStatus.PENDING) {
            throw new IllegalStateException(
                    "Cannot " + action + " application " + applicationId
                            + ": it is already " + status.getDisplayName() + ".");
        }
    }

    // ----- Payments & certificates (lists — renewals append, never overwrite) -----

    /**
     * Adds a payment record. The payment must belong to this application,
     * and an application can have only ONE initial-registration payment.
     *
     * @throws IllegalArgumentException if the payment belongs to another application
     * @throws IllegalStateException    if an initial payment already exists
     */
    public void addPayment(Payment payment) {
        Objects.requireNonNull(payment, "Payment must not be null.");
        if (!payment.getApplicationId().equals(applicationId)) {
            throw new IllegalArgumentException(
                    "Payment " + payment.getPaymentId() + " belongs to application "
                            + payment.getApplicationId() + ", not " + applicationId + ".");
        }
        if (payment.getPurpose() == PaymentPurpose.INITIAL_REGISTRATION && getInitialPayment() != null) {
            throw new IllegalStateException("This application already has an initial registration payment.");
        }
        payments.add(payment);
    }

    /**
     * Adds a certificate record. The certificate must belong to this application.
     * Certificates are normally added only after approval (Phase 3 enforces the flow).
     */
    public void addCertificate(Certificate certificate) {
        Objects.requireNonNull(certificate, "Certificate must not be null.");
        if (!certificate.getApplicationId().equals(applicationId)) {
            throw new IllegalArgumentException(
                    "Certificate " + certificate.getCertificateNo() + " belongs to application "
                            + certificate.getApplicationId() + ", not " + applicationId + ".");
        }
        certificates.add(certificate);
    }

    /** @return the initial registration payment, or {@code null} if not yet paid */
    public Payment getInitialPayment() {
        for (Payment payment : payments) {
            if (payment.getPurpose() == PaymentPurpose.INITIAL_REGISTRATION) {
                return payment;
            }
        }
        return null;
    }

    /** @return the most recent payment (initial or renewal), or {@code null} if none */
    public Payment getLatestPayment() {
        return payments.isEmpty() ? null : payments.get(payments.size() - 1);
    }

    /** @return the current (most recently issued) certificate, or {@code null} if none issued yet */
    public Certificate getCurrentCertificate() {
        return certificates.isEmpty() ? null : certificates.get(certificates.size() - 1);
    }

    /** @return {@code true} if the initial registration fee has been paid */
    public boolean isPaid() {
        Payment initial = getInitialPayment();
        return initial != null && initial.isPaid();
    }

    // ----- Getters -----

    public String getApplicationId() {
        return applicationId;
    }

    public Applicant getApplicant() {
        return applicant;
    }

    /** @return the business (polymorphic — usually a SoleProprietorship for DTI applications) */
    public Business getBusiness() {
        return business;
    }

    /** @return the 1–3 proposed names (unmodifiable) */
    public List<String> getProposedNames() {
        return proposedNames;
    }

    public LocalDate getDateSubmitted() {
        return dateSubmitted;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    /** @return the staff member who decided this application, or {@code null} while pending */
    public DTIStaff getReviewer() {
        return reviewer;
    }

    /** @return why the application was rejected, or {@code null} unless REJECTED */
    public String getRejectionReason() {
        return rejectionReason;
    }

    /** @return the approval/rejection date, or {@code null} while pending */
    public LocalDate getDateDecided() {
        return dateDecided;
    }

    /** @return all payment records in order (unmodifiable copy) — initial first, then renewals */
    public List<Payment> getPayments() {
        return Collections.unmodifiableList(new ArrayList<>(payments));
    }

    /** @return all certificate records in order (unmodifiable copy) — current one is the last */
    public List<Certificate> getCertificates() {
        return Collections.unmodifiableList(new ArrayList<>(certificates));
    }

    @Override
    public String toString() {
        return "Application [" + applicationId + ", " + status.getDisplayName()
                + ", names=" + proposedNames + ", submitted=" + dateSubmitted + "]";
    }

    // ----- Validation & helpers -----

    /**
     * Validates and copies the proposed names: 1 to {@link #MAX_PROPOSED_NAMES},
     * none blank, none duplicated ignoring case. Returns an unmodifiable copy,
     * so later changes to the caller's list cannot affect this application.
     */
    private static List<String> validateProposedNames(List<String> names) {
        if (names == null || names.isEmpty()) {
            throw new IllegalArgumentException("At least one proposed business name is required.");
        }
        if (names.size() > MAX_PROPOSED_NAMES) {
            throw new IllegalArgumentException(
                    "A maximum of " + MAX_PROPOSED_NAMES + " proposed business names is allowed, but "
                            + names.size() + " were given.");
        }
        List<String> cleaned = new ArrayList<>();
        Set<String> seenLowerCase = new HashSet<>();
        for (String name : names) {
            String trimmed = requireText(name, "Proposed business name");
            if (!seenLowerCase.add(trimmed.toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException(
                        "Duplicate proposed business name: '" + trimmed + "' (names are checked case-insensitively).");
            }
            cleaned.add(trimmed);
        }
        return Collections.unmodifiableList(cleaned);
    }

    private static String generateApplicationId() {
        return "APP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank.");
        }
        return value.trim();
    }
}
