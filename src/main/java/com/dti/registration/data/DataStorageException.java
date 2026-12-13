package com.dti.registration.data;

/**
 * Raised when the local data file cannot be read or written.
 * Unchecked so service code stays readable; the UI layer catches it and
 * shows the (already friendly) message to the user.
 */
public class DataStorageException extends RuntimeException {

    public DataStorageException(String message) {
        super(message);
    }

    public DataStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
