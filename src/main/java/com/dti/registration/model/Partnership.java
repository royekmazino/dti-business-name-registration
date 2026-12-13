package com.dti.registration.model;

import java.io.Serial;

/**
 * A business owned by two or more persons who contribute money,
 * property, or work.
 *
 * <p>Partnerships register with the SEC, NOT the DTI — the system
 * redirects the applicant (Phase 5) based on {@link #getRegisteringAgency()}.</p>
 */
public class Partnership extends Business {

    @Serial
    private static final long serialVersionUID = 1L;

    public Partnership(String businessAddress, String businessActivity, TerritorialScope territorialScope) {
        super(businessAddress, businessActivity, territorialScope);
    }

    /** Polymorphism: a partnership registers with the SEC. */
    @Override
    public RegisteringAgency getRegisteringAgency() {
        return RegisteringAgency.SEC;
    }

    @Override
    public String getBusinessTypeLabel() {
        return "Partnership";
    }
}
