package com.dti.registration.model;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * A (simulated) payment for one registration or renewal.
 *
 * <p>Implements {@link Payable}: {@link #computeTotal()} =
 * base fee + late fee + the PHP 30 documentary stamp tax.
 * The stamp tax lives in ONE constant ({@link #DOCUMENTARY_STAMP_TAX})
 * so the "plus PHP 30 on every payment" rule is edited in one place.</p>
 *
 * <p>{@code lateFee} is 0 for an initial registration and for an on-time
 * renewal. For a late renewal it is 50% of the registration fee ONLY
 * (not of the stamp tax) — computed by PaymentService in Phase 3 and
 * stored here, so the amounts on a paid record never change afterwards.</p>
 *
 * <p>Fee fields are {@code final} with no setters: once a payment record
 * exists, its amounts are fixed. The only mutations ever allowed are
 * "mark as paid" ({@link #processPayment()}).</p>
 */
public class Payment implements Payable, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** Documentary stamp tax added to every payment, in PHP. Single source of truth. */
    public static final double DOCUMENTARY_STAMP_TAX = 30.0;

    private final String paymentId;
    private final String applicationId;
    private final PaymentPurpose purpose;
    private final double baseFee;    // registration fee for the scope (or renewal fee)
    private final double lateFee;    // 0 unless this is a late renewal
    private final PaymentMethod method;

    private LocalDate paymentDate;   // null until paid
    private String referenceNo;      // null until paid
    private boolean paid;

    /**
     * Full constructor (used by tests and Phase 3 services).
     *
     * @throws IllegalArgumentException if any fee is negative or not finite
     */
    public Payment(String paymentId, String applicationId, PaymentPurpose purpose,
                   double baseFee, double lateFee, PaymentMethod method) {
        this.paymentId = requireText(paymentId, "Payment ID");
        this.applicationId = requireText(applicationId, "Application ID");
        this.purpose = Objects.requireNonNull(purpose, "Payment purpose must not be null.");
        this.baseFee = requireValidFee(baseFee, "Base fee");
        this.lateFee = requireValidFee(lateFee, "Late fee");
        this.method = Objects.requireNonNull(method, "Payment method must not be null.");
    }

    /**
     * Convenience constructor for normal use: generates the payment ID and
     * assumes no late fee. PaymentService (Phase 3) uses the full
     * constructor when a late fee applies.
     */
    public Payment(String applicationId, PaymentPurpose purpose, double baseFee, PaymentMethod method) {
        this(generatePaymentId(), applicationId, purpose, baseFee, 0.0, method);
    }

    /** Convenience constructor with an explicit late fee (late renewals, Phase 3 services/tests). */
    public Payment(String applicationId, PaymentPurpose purpose, double baseFee, double lateFee, PaymentMethod method) {
        this(generatePaymentId(), applicationId, purpose, baseFee, lateFee, method);
    }

    // ----- Payable -----

    /** @return base fee + late fee + PHP 30 documentary stamp tax */
    @Override
    public double computeTotal() {
        return baseFee + lateFee + DOCUMENTARY_STAMP_TAX;
    }

    /**
     * Rebuilds a payment exactly as it was saved in the text database
     * (used only by {@code data.DataStore} when loading). Unlike
     * {@link #processPayment(LocalDate)} this does not generate a new
     * date/reference — it restores the recorded ones; a paid payment
     * must have had both, an unpaid one neither.
     */
    public static Payment restore(String paymentId, String applicationId, PaymentPurpose purpose,
                                  double baseFee, double lateFee, PaymentMethod method,
                                  LocalDate paymentDate, String referenceNo, boolean paid) {
        Payment payment = new Payment(paymentId, applicationId, purpose, baseFee, lateFee, method);
        if (paid) {
            if (paymentDate == null) {
                throw new IllegalArgumentException("A paid payment must have a payment date.");
            }
            payment.paid = true;
            payment.paymentDate = paymentDate;
            payment.referenceNo = requireText(referenceNo, "Payment reference number");
        } else if (paymentDate != null || referenceNo != null) {
            throw new IllegalArgumentException("An unpaid payment cannot have a date or reference number.");
        }
        return payment;
    }

    /** Simulated payment, recorded with today's date. See {@link Payable}. */
    @Override
    public boolean processPayment() {
        return processPayment(LocalDate.now());
    }

    /**
     * Simulated payment with an explicit date (used by tests and Phase 3).
     *
     * @param paymentDate the date to record on the payment
     * @return {@code true} if this call marked the payment paid;
     *         {@code false} if it was already paid (nothing changes)
     */
    public boolean processPayment(LocalDate paymentDate) {
        Objects.requireNonNull(paymentDate, "Payment date must not be null.");
        if (paid) {
            return false;
        }
        this.paid = true;
        this.paymentDate = paymentDate;
        this.referenceNo = "DTI-PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return true;
    }

    // ----- Getters (no setters for the fee fields — amounts are fixed) -----

    public String getPaymentId() {
        return paymentId;
    }

    public String getApplicationId() {
        return applicationId;
    }

    public PaymentPurpose getPurpose() {
        return purpose;
    }

    public double getBaseFee() {
        return baseFee;
    }

    public double getLateFee() {
        return lateFee;
    }

    /** @return the documentary stamp tax included in {@link #computeTotal()} */
    public double getDocumentaryStampTax() {
        return DOCUMENTARY_STAMP_TAX;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    /** @return the date this payment was recorded as paid, or {@code null} if unpaid */
    public LocalDate getPaymentDate() {
        return paymentDate;
    }

    /** @return the simulated reference number, or {@code null} if unpaid */
    public String getReferenceNo() {
        return referenceNo;
    }

    public boolean isPaid() {
        return paid;
    }

    @Override
    public String toString() {
        return "Payment [" + paymentId + ", " + purpose.getDisplayName()
                + ", total=PHP " + String.format("%.2f", computeTotal())
                + (paid ? ", PAID " + referenceNo : ", unpaid") + "]";
    }

    // ----- Helpers -----

    private static String generatePaymentId() {
        return "PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private static double requireValidFee(double fee, String fieldName) {
        if (!Double.isFinite(fee) || fee < 0.0) {
            throw new IllegalArgumentException(fieldName + " must be a non-negative amount, but was: " + fee);
        }
        return fee;
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank.");
        }
        return value.trim();
    }
}
