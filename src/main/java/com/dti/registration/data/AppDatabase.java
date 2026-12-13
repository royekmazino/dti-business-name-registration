package com.dti.registration.data;

import com.dti.registration.model.Application;
import com.dti.registration.model.User;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The whole "database" of this coursework system: every user and every
 * application, kept in memory and written to one local TEXT file by
 * {@link DataStore} with BufferedWriter/BufferedReader (no MySQL yet,
 * per the brief). This class itself is just the in-memory container.
 *
 * <p>Payments and certificates are NOT stored separately — each one lives
 * inside its {@link Application}, so the object graph stays consistent.
 * When loading from text, each application is re-linked to the SAME
 * {@code Applicant} object held in {@link #users} (matched by user ID).</p>
 */
public class AppDatabase {

    private final List<User> users = new ArrayList<>();
    private final List<Application> applications = new ArrayList<>();

    /** @return all users (unmodifiable copy, insertion order) */
    public List<User> getUsers() {
        return Collections.unmodifiableList(new ArrayList<>(users));
    }

    /** @return all applications (unmodifiable copy, insertion order) */
    public List<Application> getApplications() {
        return Collections.unmodifiableList(new ArrayList<>(applications));
    }

    public void addUser(User user) {
        if (user == null) {
            throw new IllegalArgumentException("User must not be null.");
        }
        users.add(user);
    }

    public void addApplication(Application application) {
        if (application == null) {
            throw new IllegalArgumentException("Application must not be null.");
        }
        applications.add(application);
    }

    /**
     * Finds a user by username, ignoring case.
     *
     * @return the matching user, or {@code null} if there is none
     */
    public User findUserByUsername(String username) {
        if (username == null || username.isBlank()) {
            return null;
        }
        String wanted = username.trim();
        for (User user : users) {
            if (user.getUsername().equalsIgnoreCase(wanted)) {
                return user;
            }
        }
        return null;
    }

    /**
     * Finds an application by its ID.
     *
     * @return the matching application, or {@code null} if there is none
     */
    public Application findApplicationById(String applicationId) {
        if (applicationId == null || applicationId.isBlank()) {
            return null;
        }
        for (Application application : applications) {
            if (application.getApplicationId().equals(applicationId)) {
                return application;
            }
        }
        return null;
    }
}
