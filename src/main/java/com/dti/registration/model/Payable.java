package com.dti.registration.model;

/**
 * Abstraction: anything that can be paid for.
 *
 * <p>Implemented by {@link Payment}. The fee calculation and the simulated
 * payment live in {@code Payment} itself, so callers (PaymentService, Phase 3)
 * only depend on this interface — a classic polymorphism example.</p>
 */
public interface Payable {

    /**
     * Computes the total amount to pay, including the documentary stamp tax.
     *
     * @return registration/renewal fee + late fee (if any) + PHP 30 stamp tax
     */
    double computeTotal();

    /**
     * Processes the payment. Payment in this system is <em>simulated</em>:
     * no real money moves, but the payment is recorded as paid exactly once.
     *
     * @return {@code true} if this call recorded the payment as paid;
     *         {@code false} if it was already paid
     */
    boolean processPayment();
}
