package com.dti.registration.service;

import com.dti.registration.data.AppDatabase;
import com.dti.registration.data.DataStore;
import com.dti.registration.model.Applicant;
import com.dti.registration.model.DTIStaff;
import com.dti.registration.model.User;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Single-device implementation of {@link AuthService}: accounts live in the
 * local {@link AppDatabase} (see the {@code data} package).
 * The remote counterpart is {@code RemoteAuthService} in the {@code network} package.
 */
public class LocalAuthService implements AuthService {

    private final DataStore dataStore;
    private final AppDatabase database;

    public LocalAuthService(DataStore dataStore) {
        if (dataStore == null) {
            throw new IllegalArgumentException("DataStore must not be null.");
        }
        this.dataStore = dataStore;
        this.database = dataStore.getDatabase();
        seedSampleStaffIfEmpty();
    }

    @Override
    public Applicant registerApplicant(String username, String rawPassword,
                                       String fullName, String residentialAddress, LocalDate birthDate,
                                       String citizenship, String tin) {
        String cleanUsername = requireText(username, "Username");
        validateUsername(cleanUsername);
        validatePassword(rawPassword);
        if (database.findUserByUsername(cleanUsername) != null) {
            throw new ValidationException(
                    "The username '" + cleanUsername + "' is already taken. Please choose another one.");
        }
        if (birthDate == null) {
            throw new ValidationException("Please enter your date of birth.");
        }

        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword(rawPassword, salt);
        Applicant applicant;
        try {
            applicant = new Applicant(generateUserId(), cleanUsername, salt, hash,
                    fullName, residentialAddress, birthDate, citizenship, tin);
        } catch (IllegalArgumentException e) {
            throw new ValidationException(e.getMessage(), e);
        }
        database.addUser(applicant);
        dataStore.save();
        return applicant;
    }

    @Override
    public User login(String username, String rawPassword) {
        User user = database.findUserByUsername(username == null ? "" : username.trim());
        if (user == null || !user.login(rawPassword)) {
            throw new ValidationException("Incorrect username or password. Please try again.");
        }
        return user;
    }

    @Override
    public void logout(User user) {
        if (user != null) {
            user.logout();
        }
    }

    @Override
    public User findByUsername(String username) {
        return database.findUserByUsername(username);
    }

    @Override
    public boolean isUsernameTaken(String username) {
        return database.findUserByUsername(username) != null;
    }

    /**
     * Creates the sample staff account if it does not exist yet.
     * The password is hashed immediately — only salt + hash are stored.
     */
    public void seedSampleStaffIfEmpty() {
        if (database.findUserByUsername(AuthService.SAMPLE_STAFF_USERNAME) != null) {
            return;
        }
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword(AuthService.SAMPLE_STAFF_PASSWORD, salt);
        DTIStaff staff = new DTIStaff(generateUserId(), AuthService.SAMPLE_STAFF_USERNAME, salt, hash,
                AuthService.SAMPLE_STAFF_EMPLOYEE_ID, AuthService.SAMPLE_STAFF_POSITION);
        database.addUser(staff);
        dataStore.save();
    }

    private void validateUsername(String username) {
        if (username.length() < 3) {
            throw new ValidationException("Username must be at least 3 characters long.");
        }
        if (!username.matches("[A-Za-z0-9_.-]+")) {
            throw new ValidationException(
                    "Username may only contain letters, numbers, dots, underscores, and hyphens.");
        }
    }

    private void validatePassword(String rawPassword) {
        if (rawPassword == null || rawPassword.length() < 8) {
            throw new ValidationException("Password must be at least 8 characters long.");
        }
        boolean hasLetter = rawPassword.chars().anyMatch(Character::isLetter);
        boolean hasDigit = rawPassword.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            throw new ValidationException("Password must contain at least one letter and one number.");
        }
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldName + " must not be blank.");
        }
        return value.trim();
    }

    private static String generateUserId() {
        return "USR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
