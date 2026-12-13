/**
 * Business rules only: validation, fees, simulated payment, approve/reject, renewal.
 *
 * <p>Phase 2 already contained {@code PasswordUtil} (salted SHA-256 hashing),
 * because {@code User.login(...)} in the model package needs it. Phase 3 adds
 * {@code AuthService}, {@code ApplicationService}, {@code PaymentService},
 * {@code ReviewService}, and {@code ValidationException} for friendly,
 * user-facing error messages. Services talk to the {@code data} package
 * and never to JavaFX controls.</p>
 */
package com.dti.registration.service;
