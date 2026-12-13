package com.dti.registration.model;

/**
 * The government agency where a business type must be registered.
 *
 * <p>Only sole proprietorships register with the DTI. The UI asks the
 * chosen {@link Business} for its agency through polymorphism
 * ({@code getRegisteringAgency()}) and branches on this enum —
 * never with {@code if-else} on business type names.</p>
 */
public enum RegisteringAgency {

    DTI("DTI", "Department of Trade and Industry"),
    SEC("SEC", "Securities and Exchange Commission"),
    CDA("CDA", "Cooperative Development Authority");

    private final String code;
    private final String fullName;

    RegisteringAgency(String code, String fullName) {
        this.code = code;
        this.fullName = fullName;
    }

    /** @return the short agency acronym, e.g. {@code "SEC"} */
    public String getCode() {
        return code;
    }

    /** @return the full agency name, e.g. {@code "Securities and Exchange Commission"} */
    public String getFullName() {
        return fullName;
    }

    /** @return {@code true} only for the DTI — the agency this system serves */
    public boolean isDTI() {
        return this == DTI;
    }

    @Override
    public String toString() {
        return code + " - " + fullName;
    }
}
