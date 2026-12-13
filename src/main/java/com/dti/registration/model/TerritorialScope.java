package com.dti.registration.model;

/**
 * The territorial scope of a business name registration, with its fee.
 *
 * <p>This is the single source of truth for the registration fee:
 * the fee is looked up here and nowhere else in the system.</p>
 */
public enum TerritorialScope {

    BARANGAY(200.0, "Barangay"),
    CITY_OR_MUNICIPALITY(500.0, "City / Municipality"),
    REGIONAL(1000.0, "Regional"),
    NATIONAL(2000.0, "National");

    private final double fee;
    private final String displayName;

    TerritorialScope(double fee, String displayName) {
        this.fee = fee;
        this.displayName = displayName;
    }

    /** @return the registration fee in PHP for this scope (stamp tax not included) */
    public double getFee() {
        return fee;
    }

    /** @return the human-readable label shown in the GUI */
    public String getDisplayName() {
        return displayName;
    }

    /** Combo boxes show this text automatically. */
    @Override
    public String toString() {
        return displayName;
    }
}
