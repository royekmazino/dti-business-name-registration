package com.dti.registration.model;

/**
 * How a payment was (simulated-)paid. All methods are simulated in this
 * coursework system — choosing one records the payment, no real charge occurs.
 */
public enum PaymentMethod {

    SIMULATED_CARD("Card (simulated)"),
    SIMULATED_E_WALLET("E-wallet (simulated)"),
    CASH_AT_COUNTER("Cash at counter (simulated)");

    private final String displayName;

    PaymentMethod(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
