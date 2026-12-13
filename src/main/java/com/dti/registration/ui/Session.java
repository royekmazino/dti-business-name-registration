package com.dti.registration.ui;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.DTIStaff;
import com.dti.registration.model.User;

/**
 * Holds the currently logged-in user for this app run (UI layer only).
 *
 * <p>Deliberately simple: the services remain the source of truth for
 * accounts and data; this class just answers "who is using the app right
 * now?" for the views and the sidebar. It is never saved to disk.</p>
 */
public class Session {

    private User currentUser;

    public void setCurrentUser(User user) {
        this.currentUser = user;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void clear() {
        currentUser = null;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    /** @return the current user as an {@link Applicant}, or {@code null} if not an applicant */
    public Applicant currentApplicant() {
        return currentUser instanceof Applicant applicant ? applicant : null;
    }

    /** @return the current user as a {@link DTIStaff}, or {@code null} if not staff */
    public DTIStaff currentStaff() {
        return currentUser instanceof DTIStaff staff ? staff : null;
    }
}
