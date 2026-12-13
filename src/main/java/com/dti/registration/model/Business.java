package com.dti.registration.model;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Abstract class: the business being registered.
 *
 * <p>This class holds the ONE canonical attribute set (Phase 1 fix #1).
 * The four subclasses add no fields — they differ only in behaviour:</p>
 * <ul>
 *   <li>{@link SoleProprietorship} → registers with the DTI</li>
 *   <li>{@link Partnership} → registers with the SEC</li>
 *   <li>{@link Corporation} → registers with the SEC</li>
 *   <li>{@link Cooperative} → registers with the CDA</li>
 * </ul>
 *
 * <p>Territorial scope and business activity live ONLY here (Phase 1 fix #2),
 * so the registration fee always comes from
 * {@code business.getTerritorialScope().getFee()} — no duplication.</p>
 */
public abstract class Business implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String businessAddress;
    private String businessActivity;
    private TerritorialScope territorialScope;

    /**
     * The approved business name. {@code null} until DTI staff approve the
     * application and choose one of the proposed names. Once set it can
     * never be changed (a registration cannot be silently renamed here).
     */
    private String registeredBusinessName;

    protected Business(String businessAddress, String businessActivity, TerritorialScope territorialScope) {
        this.businessAddress = requireText(businessAddress, "Business address");
        this.businessActivity = requireText(businessActivity, "Business activity");
        this.territorialScope = Objects.requireNonNull(territorialScope, "Territorial scope must not be null.");
    }

    // ----- Polymorphism: each subclass answers differently -----

    /**
     * @return the agency this business type must register with.
     *         Callers branch on this enum — never on type names.
     */
    public abstract RegisteringAgency getRegisteringAgency();

    /** @return human-readable kind of business, e.g. {@code "Sole Proprietorship"} */
    public abstract String getBusinessTypeLabel();

    /** Convenience helper built on the polymorphic method above. */
    public boolean isRegisteredWithDTI() {
        return getRegisteringAgency().isDTI();
    }

    // ----- Registered name (set exactly once, at approval) -----

    /** @return the approved business name, or {@code null} while not yet approved */
    public String getRegisteredBusinessName() {
        return registeredBusinessName;
    }

    /**
     * Records the approved name. Called by Application approval (Phase 3 service).
     *
     * @throws IllegalStateException if a name was already approved (cannot be changed)
     */
    public void setRegisteredBusinessName(String registeredBusinessName) {
        if (this.registeredBusinessName != null) {
            throw new IllegalStateException(
                    "Registered business name is already set to '" + this.registeredBusinessName + "' and cannot be changed.");
        }
        this.registeredBusinessName = requireText(registeredBusinessName, "Registered business name");
    }

    // ----- Ordinary validated attributes -----

    public String getBusinessAddress() {
        return businessAddress;
    }

    public void setBusinessAddress(String businessAddress) {
        this.businessAddress = requireText(businessAddress, "Business address");
    }

    public String getBusinessActivity() {
        return businessActivity;
    }

    public void setBusinessActivity(String businessActivity) {
        this.businessActivity = requireText(businessActivity, "Business activity");
    }

    public TerritorialScope getTerritorialScope() {
        return territorialScope;
    }

    public void setTerritorialScope(TerritorialScope territorialScope) {
        this.territorialScope = Objects.requireNonNull(territorialScope, "Territorial scope must not be null.");
    }

    @Override
    public String toString() {
        String name = registeredBusinessName != null ? registeredBusinessName : "(not yet registered)";
        return getBusinessTypeLabel() + " [" + name + ", " + territorialScope.getDisplayName() + "]";
    }

    /** Shared validation helper (also used by User in this package). */
    protected static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank.");
        }
        return value.trim();
    }
}
