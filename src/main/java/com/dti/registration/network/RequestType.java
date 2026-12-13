package com.dti.registration.network;

/**
 * Every operation a client can ask the {@code DTIServer} to perform.
 * One enum constant = one request kind (see {@link Request} / {@link Response}).
 */
public enum RequestType {
    /** Connection test used by "Connect to server" before swapping services. */
    PING,
    /** Create an applicant account (no login needed). */
    REGISTER_APPLICANT,
    /** Verify credentials; the server replies with a session token. */
    LOGIN,
    /** End the session identified by the request's token. */
    LOGOUT,
    /** Look up a user by username (staff only, server-side). */
    FIND_USER,
    /** File a new application (applicant, from their token identity). */
    SUBMIT_APPLICATION,
    /** Is this proposed name already registered/pending? */
    NAME_CHECK,
    /** The logged-in applicant's own applications. */
    LIST_MY_APPLICATIONS,
    /** Every application in the system (staff only). */
    LIST_ALL_APPLICATIONS,
    /** Pending applications awaiting review (staff only). */
    LIST_PENDING_APPLICATIONS,
    /** One application by ID (owner applicant or staff only). */
    FIND_APPLICATION,
    /** Pay the initial registration fee (owning applicant only). */
    PAY_INITIAL,
    /** Renew a certificate, creating its own renewal payment (owning applicant only). */
    RENEW_CERTIFICATE,
    /** Approve a paid application and issue its certificate (staff only). */
    APPROVE_APPLICATION,
    /** Reject a paid application with a reason (staff only). */
    REJECT_APPLICATION
}
