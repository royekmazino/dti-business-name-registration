package com.dti.registration.service;

/**
 * A business-rule violation with a friendly, user-facing message
 * (e.g. "That business name is already registered.").
 *
 * <p>Services throw this instead of returning error codes or printing
 * messages, so the UI layer can catch it once and show every failure
 * the same way: a friendly alert dialog. Unchecked so service method
 * signatures stay clean for coursework.</p>
 */
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }

    public ValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
