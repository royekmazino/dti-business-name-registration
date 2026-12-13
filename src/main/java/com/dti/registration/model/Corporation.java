package com.dti.registration.model;

import java.io.Serial;

/**
 * A business with its own legal personality, separate from its owners.
 *
 * <p>Corporations register with the SEC, NOT the DTI — the system
 * redirects the applicant (Phase 5) based on {@link #getRegisteringAgency()}.</p>
 */
public class Corporation extends Business {

    @Serial
    private static final long serialVersionUID = 1L;

    public Corporation(String businessAddress, String businessActivity, TerritorialScope territorialScope) {
        super(businessAddress, businessActivity, territorialScope);
    }

    /** Polymorphism: a corporation registers with the SEC. */
    @Override
    public RegisteringAgency getRegisteringAgency() {
        return RegisteringAgency.SEC;
    }

    @Override
    public String getBusinessTypeLabel() {
        return "Corporation";
    }
}
