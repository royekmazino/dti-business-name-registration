package com.dti.registration.model;

/**
 * Why a {@link Payment} was made.
 *
 * <p>Separating the purpose is what gives every renewal its own payment
 * record: an application can have one {@link #INITIAL_REGISTRATION} payment
 * and, over the years, several {@link #RENEWAL} payments.</p>
 */
public enum PaymentPurpose {

    INITIAL_REGISTRATION("Initial registration"),
    RENEWAL("Renewal");

    private final String displayName;

    PaymentPurpose(String displayName) {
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
