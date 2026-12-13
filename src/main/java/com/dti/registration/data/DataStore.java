package com.dti.registration.data;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Loads and saves the {@link AppDatabase} with Java serialization to a local file.
 *
 * <p>Design notes for students:</p>
 * <ul>
 *   <li>ONE {@code DataStore} instance is shared by all services (created once
 *       in {@code MainApp}), so every service works on the SAME in-memory
 *       database. {@link #getDatabase()} loads the file once and caches it;
 *       {@link #save()} writes the current cached copy back to disk.</li>
 *   <li>The default file is {@code data/dti-data.ser} in the project working
 *       directory, created at runtime (it is git-ignored). Tests pass their
 *       own temporary path via {@link #DataStore(Path)}.</li>
 *   <li>All model classes implement {@code Serializable}; only the transient
 *       "logged in" flag of a user is excluded, on purpose.</li>
 * </ul>
 */
public class DataStore {

    /** Default location of the serialized data file, relative to the working directory. */
    public static final Path DEFAULT_FILE = Path.of("data", "dti-data.ser");

    private final Path file;
    private AppDatabase database;   // cache: loaded once, then kept in memory

    /** Uses the default file {@code data/dti-data.ser}. */
    public DataStore() {
        this(DEFAULT_FILE);
    }

    /** Uses the given file (tests pass a temporary file here). */
    public DataStore(Path file) {
        if (file == null || file.toString().isBlank()) {
            throw new IllegalArgumentException("Data file path must not be blank.");
        }
        this.file = file;
    }

    public Path getFile() {
        return file;
    }

    /**
     * Returns the in-memory database, loading it from the file on first use.
     * If the file does not exist yet, a new empty database is created and
     * saved immediately (first run of the program).
     */
    public synchronized AppDatabase getDatabase() {
        if (database == null) {
            database = loadFromFile();
        }
        return database;
    }

    /** Writes the current in-memory database to the file. Called after every change. */
    public synchronized void save() {
        saveToFile(getDatabase());
    }

    // ----- File I/O (the only place Object*Stream appears in the project) -----

    private AppDatabase loadFromFile() {
        if (!Files.exists(file)) {
            AppDatabase fresh = new AppDatabase();
            saveToFile(fresh);
            return fresh;
        }
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(file))) {
            Object loaded = in.readObject();
            if (loaded instanceof AppDatabase appDatabase) {
                return appDatabase;
            }
            throw new DataStorageException(
                    "The data file '" + file + "' does not contain a valid DTI database. "
                            + "Delete the file and restart the program to start fresh.");
        } catch (IOException | ClassNotFoundException e) {
            throw new DataStorageException(
                    "Could not read the data file '" + file + "'. "
                            + "The file may be corrupted — delete it and restart the program to start fresh.", e);
        }
    }

    private void saveToFile(AppDatabase toSave) {
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(file))) {
                out.writeObject(toSave);
            }
        } catch (IOException e) {
            throw new DataStorageException(
                    "Could not save data to '" + file + "'. Check that the folder is writable.", e);
        }
    }
}
