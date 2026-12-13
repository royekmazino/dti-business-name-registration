package com.dti.registration.model;

/**
 * Abstraction: anything that can log in and out.
 *
 * <p>Implemented by {@link User}. The service layer (AuthService, Phase 3)
 * finds the user by username first, then calls {@code login} here to check
 * the password. The raw password is never stored — only compared against
 * the stored salted hash.</p>
 */
public interface Authenticatable {

    /**
     * Checks the given raw (plain-text, just typed by the user) password
     * against the stored salted hash.
     *
     * @param password the plain-text password entered at login
     * @return {@code true} if the password matches and the user is now logged in
     */
    boolean login(String password);

    /** Logs the user out. After this call, {@link #isLoggedIn()} is {@code false}. */
    void logout();

    /** @return {@code true} while this user is currently logged in */
    boolean isLoggedIn();
}
