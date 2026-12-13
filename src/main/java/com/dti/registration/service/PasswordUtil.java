package com.dti.registration.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Salted password hashing utilities (coursework level).
 *
 * <p><b>This class was moved forward from Phase 3</b> because
 * {@code User.login(...)} in the model package needs it already in Phase 2.
 * It is the ONLY service-package class in Phase 2; all other services
 * arrive in Phase 3.</p>
 *
 * <p>How it works, in simple terms:</p>
 * <ul>
 *   <li>{@link #generateSalt()} creates a random salt (16 bytes, Base64 text).</li>
 *   <li>{@link #hashPassword(String, String)} computes SHA-256 of
 *       {@code salt bytes + password bytes} and returns Base64 text.</li>
 *   <li>{@link #matches(String, String, String)} recomputes the hash and compares
 *       in constant time, so login timing does not leak how many characters matched.</li>
 * </ul>
 *
 * <p>Only the salt and the hash are ever stored. The plain-text password is not
 * stored anywhere. Note for your defence: production systems should use bcrypt
 * or Argon2 — salted SHA-256 is the teachable minimum used here.</p>
 */
public final class PasswordUtil {

    private static final int SALT_BYTES = 16;

    /** Utility class — no instances. */
    private PasswordUtil() {
    }

    /** @return a new random salt, encoded as Base64 text */
    public static String generateSalt() {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    /**
     * Hashes a plain-text password together with the given salt.
     *
     * @param rawPassword the plain-text password (never stored)
     * @param saltBase64  a salt previously returned by {@link #generateSalt()}
     * @return the Base64-encoded SHA-256 hash — this is what gets stored
     * @throws IllegalArgumentException if the password is blank or the salt is not valid Base64
     */
    public static String hashPassword(String rawPassword, String saltBase64) {
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new IllegalArgumentException("Password must not be blank.");
        }
        if (saltBase64 == null || saltBase64.isBlank()) {
            throw new IllegalArgumentException("Password salt must not be blank.");
        }
        try {
            byte[] salt = Base64.getDecoder().decode(saltBase64);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(salt);
            byte[] hash = digest.digest(rawPassword.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Password salt is not valid Base64.", e);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is guaranteed to exist on every Java platform.
            throw new IllegalStateException("SHA-256 is not available on this system.", e);
        }
    }

    /**
     * Checks a login attempt against a stored hash.
     *
     * @param rawPassword   the plain-text password typed at login
     * @param saltBase64    the salt stored for this user
     * @param expectedHash  the hash stored for this user
     * @return {@code true} only if the recomputed hash equals the stored hash
     */
    public static boolean matches(String rawPassword, String saltBase64, String expectedHash) {
        if (rawPassword == null || rawPassword.isBlank()
                || saltBase64 == null || saltBase64.isBlank()
                || expectedHash == null || expectedHash.isBlank()) {
            return false;
        }
        String actualHash;
        try {
            actualHash = hashPassword(rawPassword, saltBase64);
        } catch (IllegalArgumentException e) {
            return false;
        }
        // MessageDigest.isEqual compares in constant time (no early exit).
        return MessageDigest.isEqual(
                actualHash.getBytes(StandardCharsets.UTF_8),
                expectedHash.getBytes(StandardCharsets.UTF_8));
    }
}
