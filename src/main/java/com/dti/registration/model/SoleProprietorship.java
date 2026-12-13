package com.dti.registration.model;

import java.io.Serial;

/**
 * A business owned and managed by one person, who is personally
 * responsible for its debts.
 *
 * <p>This is the ONLY business type that registers with the DTI,
 * so it is the only one that may proceed in this system.</p>
 */
public class SoleProprietorship extends Business {

    @Serial
    private static final long serialVersionUID = 1L;

    public SoleProprietorship(String businessAddress, String businessActivity, TerritorialScope territorialScope) {
        super(businessAddress, businessActivity, territorialScope);
    }

    /** Polymorphism: a sole proprietorship registers with the DTI. */
    @Override
    public RegisteringAgency getRegisteringAgency() {
        return RegisteringAgency.DTI;
    }

    @Override
    public String getBusinessTypeLabel() {
        return "Sole Proprietorship";
    }
}
