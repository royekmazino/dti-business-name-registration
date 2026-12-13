package com.dti.registration.network;

import com.dti.registration.model.Business;
import com.dti.registration.model.Cooperative;
import com.dti.registration.model.Corporation;
import com.dti.registration.model.Partnership;
import com.dti.registration.model.SoleProprietorship;
import com.dti.registration.model.TerritorialScope;

/**
 * Wire encoding for a business type.
 *
 * <p>The client UI already builds the proper {@link Business} subclass and
 * asks it {@code getRegisteringAgency()} (the polymorphic, authoritative
 * check). To send the *choice* over the network we convert it to this enum;
 * the server converts it back with {@link #create(...)} and then runs the
 * normal local services — including the agency rule — on the rebuilt object.
 * The {@code instanceof} chain in {@link #fromBusiness(Business)} is only
 * this encoding step; no business decision is ever made from it.</p>
 */
public enum BusinessKind {

    SOLE_PROPRIETORSHIP,
    PARTNERSHIP,
    CORPORATION,
    COOPERATIVE;

    /** Rebuilds the model object on the server side. */
    public Business create(String address, String activity, TerritorialScope scope) {
        return switch (this) {
            case SOLE_PROPRIETORSHIP -> new SoleProprietorship(address, activity, scope);
            case PARTNERSHIP -> new Partnership(address, activity, scope);
            case CORPORATION -> new Corporation(address, activity, scope);
            case COOPERATIVE -> new Cooperative(address, activity, scope);
        };
    }

    /** Encodes the client's chosen business object for the wire. */
    public static BusinessKind fromBusiness(Business business) {
        if (business instanceof SoleProprietorship) {
            return SOLE_PROPRIETORSHIP;
        }
        if (business instanceof Partnership) {
            return PARTNERSHIP;
        }
        if (business instanceof Corporation) {
            return CORPORATION;
        }
        if (business instanceof Cooperative) {
            return COOPERATIVE;
        }
        throw new IllegalArgumentException("Unknown business type: " + business);
    }
}
