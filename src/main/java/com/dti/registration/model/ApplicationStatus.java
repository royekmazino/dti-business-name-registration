package com.dti.registration.model;

/**
 * The state of a registration {@link Application}.
 *
 * <p>Every application starts as {@link #PENDING}. DTI staff move it to
 * {@link #APPROVED} (a certificate is issued) or {@link #REJECTED}
 * (a reason is required). Once decided, the status never changes again.</p>
 */
public enum ApplicationStatus {

    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    private final String displayName;

    ApplicationStatus(String displayName) {
        this.displayName = displayName;
    }

    /** @return the label used for the status badge in the GUI */
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
