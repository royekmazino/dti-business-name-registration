package com.dti.registration.model;

import java.io.Serial;

/**
 * A DTI employee who reviews applications. Extends {@link User} —
 * the login details are inherited.
 *
 * <p>This class is deliberately just an identity: the approve/reject
 * actions live in ReviewService (Phase 3), which records <em>which</em>
 * staff member decided each application ({@code Application.reviewer}).</p>
 */
public class DTIStaff extends User {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String employeeId;
    private final String position;

    public DTIStaff(String userId, String username, String passwordSalt, String passwordHash,
                    String employeeId, String position) {
        super(userId, username, passwordSalt, passwordHash);
        this.employeeId = requireText(employeeId, "Employee ID");
        this.position = requireText(position, "Position");
    }

    @Override
    public String getRoleLabel() {
        return "DTI Staff";
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public String getPosition() {
        return position;
    }
}
