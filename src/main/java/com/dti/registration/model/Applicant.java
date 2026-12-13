package com.dti.registration.model;

import java.io.Serial;
import java.time.LocalDate;
import java.time.Period;
import java.util.Objects;

/**
 * The business owner who files applications. Extends {@link User} —
 * the login details are inherited; the fields below are the owner's
 * personal information required by the DTI registration form.
 *
 * <p>All fields are immutable (set once in the constructor). There is no
 * profile-editing screen in this system, so no setters are needed.</p>
 */
public class Applicant extends User {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String fullName;
    private final String residentialAddress;
    private final LocalDate birthDate;   // LocalDate, not java.util.Date (Phase 1 fix #6)
    private final String citizenship;
    private final String tin;

    public Applicant(String userId, String username, String passwordSalt, String passwordHash,
                     String fullName, String residentialAddress, LocalDate birthDate,
                     String citizenship, String tin) {
        super(userId, username, passwordSalt, passwordHash);
        this.fullName = requireText(fullName, "Full name");
        this.residentialAddress = requireText(residentialAddress, "Residential address");
        this.birthDate = Objects.requireNonNull(birthDate, "Birth date must not be null.");
        if (birthDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Birth date cannot be in the future.");
        }
        this.citizenship = requireText(citizenship, "Citizenship");
        this.tin = requireText(tin, "TIN");
    }

    @Override
    public String getRoleLabel() {
        return "Applicant";
    }

    /**
     * @param onDate the date to test (usually the application date)
     * @return the applicant's age in whole years on that date
     */
    public int getAgeOn(LocalDate onDate) {
        Objects.requireNonNull(onDate, "Date to test must not be null.");
        if (onDate.isBefore(birthDate)) {
            return 0;
        }
        return Period.between(birthDate, onDate).getYears();
    }

    /**
     * The DTI rule in the brief: the owner must be at least 18 years old.
     *
     * @param onDate the date to test (usually the application date)
     * @return {@code true} if the applicant is 18 or older on that date
     */
    public boolean isAtLeast18On(LocalDate onDate) {
        return getAgeOn(onDate) >= 18;
    }

    public String getFullName() {
        return fullName;
    }

    public String getResidentialAddress() {
        return residentialAddress;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public String getCitizenship() {
        return citizenship;
    }

    public String getTin() {
        return tin;
    }
}
