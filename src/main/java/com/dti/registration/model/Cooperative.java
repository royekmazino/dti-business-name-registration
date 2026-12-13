package com.dti.registration.model;

import java.io.Serial;

/**
 * A business owned and run by its members.
 *
 * <p>Cooperatives register with the CDA (Cooperative Development Authority),
 * NOT the DTI — the system redirects the applicant (Phase 5)
 * based on {@link #getRegisteringAgency()}.</p>
 */
public class Cooperative extends Business {

    @Serial
    private static final long serialVersionUID = 1L;

    public Cooperative(String businessAddress, String businessActivity, TerritorialScope territorialScope) {
        super(businessAddress, businessActivity, territorialScope);
    }

    /** Polymorphism: a cooperative registers with the CDA. */
    @Override
    public RegisteringAgency getRegisteringAgency() {
        return RegisteringAgency.CDA;
    }

    @Override
    public String getBusinessTypeLabel() {
        return "Cooperative";
    }
}
