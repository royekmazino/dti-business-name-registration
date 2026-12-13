package com.dti.registration.data;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.ApplicationStatus;
import com.dti.registration.model.Business;
import com.dti.registration.model.Certificate;
import com.dti.registration.model.Cooperative;
import com.dti.registration.model.Corporation;
import com.dti.registration.model.DTIStaff;
import com.dti.registration.model.Partnership;
import com.dti.registration.model.Payment;
import com.dti.registration.model.PaymentMethod;
import com.dti.registration.model.PaymentPurpose;
import com.dti.registration.model.SoleProprietorship;
import com.dti.registration.model.TerritorialScope;
import com.dti.registration.model.User;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads and saves the {@link AppDatabase} as an organized plain-text file
 * using {@link BufferedWriter} / {@link BufferedReader} — the simple
 * file-based database for this coursework (no MySQL yet).
 *
 * <p>Current format (v2) — labeled blocks, one field per line, so the file
 * reads like a neat report in Notepad:</p>
 * <pre>
 * DTI-DATA-v2
 *
 * === USERS ===
 * [USER:APPLICANT]
 * userId = USR-3C93D31D
 * username = Royeks
 * passwordSalt = ...
 * passwordHash = ...
 * fullName = Mariano Quezon III
 * residentialAddress = Prk. Nangka-A, Brgy. San Miguel, Digos City
 * birthDate = 2000-01-01
 * citizenship = Filipino
 * tin = 123-456-789-000
 *
 * === APPLICATIONS ===
 * [APPLICATION]
 * applicationId = APP-4EAB44CE
 * applicantUserId = USR-3C93D31D
 * businessKind = SOLE_PROPRIETORSHIP
 * ...
 * status = PENDING
 * reviewerUserId = -
 * proposedNameCount = 1
 * proposedName1 = Sari Sari Store
 *   [PAYMENT]
 *   paymentId = PAY-E4C5A54CE
 *   ...
 *   [/PAYMENT]
 * [/APPLICATION]
 * </pre>
 * <p>A {@code -} alone means "no value" (null); a real {@code -} typed by a
 * user is written as {@code \-}. Backslashes and newlines in values are
 * escaped, so any text round-trips safely. Passwords are only ever in the
 * file as salted hashes (see PasswordUtil).</p>
 *
 * <p>The loader also still reads the older v1 pipe format
 * ({@code USER|STAFF|...} one line per record), so existing data files are
 * preserved and automatically rewritten in v2 on the next save.</p>
 *
 * <p>Where is the file? {@link #resolveDefaultFile()}: a {@code dti.data.file}
 * system property wins; otherwise the {@code data} folder of the project
 * (found by walking up from the launch folder looking for {@code pom.xml},
 * so launching from a subfolder still finds the same file); otherwise a
 * stable folder under the user's home directory.</p>
 *
 * <p>One shared {@code DataStore} instance is used by all services (created
 * once in {@code MainApp}): {@link #getDatabase()} loads once and caches,
 * {@link #save()} writes the current copy after every change.</p>
 */
public class DataStore {

    /** Default location of the text data file (see class Javadoc for how it is resolved). */
    public static final Path DEFAULT_FILE = resolveDefaultFile();

    private static final String HEADER_V1 = "DTI-DATA-v1";
    private static final String HEADER_V2 = "DTI-DATA-v2";
    private static final String NULL_TOKEN_V1 = "\\0";

    private final Path file;
    private AppDatabase database;   // cache: loaded once, then kept in memory

    /** Uses {@link #resolveDefaultFile()}. */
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
     * Finds the default data file: system-property override, else the project
     * {@code data} folder (walking up from the working directory to {@code pom.xml}),
     * else {@code ~/.dti-business-name-registration/dti-data.txt}.
     */
    static Path resolveDefaultFile() {
        String override = System.getProperty("dti.data.file");
        if (override != null && !override.isBlank()) {
            return Path.of(override.trim());
        }
        Path dir = Path.of(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
        while (dir != null) {
            if (Files.exists(dir.resolve("pom.xml"))) {
                return dir.resolve("data").resolve("dti-data.txt");
            }
            dir = dir.getParent();
        }
        return Path.of(System.getProperty("user.home", "."), ".dti-business-name-registration", "dti-data.txt");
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

    /** Writes the current in-memory database to the file (BufferedWriter). Called after every change. */
    public synchronized void save() {
        saveToFile(getDatabase());
    }

    // ----- Saving (v2 organized blocks, BufferedWriter) -----

    private void saveToFile(AppDatabase toSave) {
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
                writer.write(HEADER_V2);
                writer.newLine();

                writer.newLine();
                writer.write("=== USERS ===");
                writer.newLine();
                for (User user : toSave.getUsers()) {
                    writeUser(writer, user);
                    writer.newLine();
                }

                writer.write("=== APPLICATIONS ===");
                writer.newLine();
                for (Application application : toSave.getApplications()) {
                    writeApplication(writer, application);
                    writer.newLine();
                }
            }
        } catch (IOException e) {
            throw new DataStorageException(
                    "Could not save data to '" + file + "'. Check that the folder is writable.", e);
        }
    }

    private void writeUser(BufferedWriter writer, User user) throws IOException {
        if (user instanceof Applicant a) {
            writer.write("[USER:APPLICANT]");
            writer.newLine();
            writeField(writer, "", "userId", a.getUserId());
            writeField(writer, "", "username", a.getUsername());
            writeField(writer, "", "passwordSalt", a.getPasswordSaltForStorage());
            writeField(writer, "", "passwordHash", a.getPasswordHashForStorage());
            writeField(writer, "", "fullName", a.getFullName());
            writeField(writer, "", "residentialAddress", a.getResidentialAddress());
            writeField(writer, "", "birthDate", a.getBirthDate().toString());
            writeField(writer, "", "citizenship", a.getCitizenship());
            writeField(writer, "", "tin", a.getTin());
        } else if (user instanceof DTIStaff s) {
            writer.write("[USER:STAFF]");
            writer.newLine();
            writeField(writer, "", "userId", s.getUserId());
            writeField(writer, "", "username", s.getUsername());
            writeField(writer, "", "passwordSalt", s.getPasswordSaltForStorage());
            writeField(writer, "", "passwordHash", s.getPasswordHashForStorage());
            writeField(writer, "", "employeeId", s.getEmployeeId());
            writeField(writer, "", "position", s.getPosition());
        } else {
            throw new DataStorageException("Unknown user type in database: " + user.getClass().getName());
        }
    }

    private void writeApplication(BufferedWriter writer, Application app) throws IOException {
        Business business = app.getBusiness();
        writer.write("[APPLICATION]");
        writer.newLine();
        writeField(writer, "", "applicationId", app.getApplicationId());
        writeField(writer, "", "applicantUserId", app.getApplicant().getUserId());
        writeField(writer, "", "businessKind", businessKindToken(business));
        writeField(writer, "", "businessAddress", business.getBusinessAddress());
        writeField(writer, "", "businessActivity", business.getBusinessActivity());
        writeField(writer, "", "territorialScope", business.getTerritorialScope().name());
        writeField(writer, "", "dateSubmitted", app.getDateSubmitted().toString());
        writeField(writer, "", "status", app.getStatus().name());
        writeField(writer, "", "reviewerUserId", app.getReviewer() == null ? null : app.getReviewer().getUserId());
        writeField(writer, "", "rejectionReason", app.getRejectionReason());
        writeField(writer, "", "dateDecided", app.getDateDecided() == null ? null : app.getDateDecided().toString());
        writeField(writer, "", "registeredBusinessName", business.getRegisteredBusinessName());
        List<String> names = app.getProposedNames();
        writeField(writer, "", "proposedNameCount", Integer.toString(names.size()));
        for (int i = 0; i < names.size(); i++) {
            writeField(writer, "", "proposedName" + (i + 1), names.get(i));
        }

        for (Payment p : app.getPayments()) {
            writer.write("  [PAYMENT]");
            writer.newLine();
            writeField(writer, "  ", "paymentId", p.getPaymentId());
            writeField(writer, "  ", "applicationId", p.getApplicationId());
            writeField(writer, "  ", "purpose", p.getPurpose().name());
            writeField(writer, "  ", "baseFee", Double.toString(p.getBaseFee()));
            writeField(writer, "  ", "lateFee", Double.toString(p.getLateFee()));
            writeField(writer, "  ", "method", p.getMethod().name());
            writeField(writer, "  ", "paymentDate", p.getPaymentDate() == null ? null : p.getPaymentDate().toString());
            writeField(writer, "  ", "referenceNo", p.getReferenceNo());
            writeField(writer, "  ", "paid", Boolean.toString(p.isPaid()));
            writer.write("  [/PAYMENT]");
            writer.newLine();
        }
        for (Certificate c : app.getCertificates()) {
            writer.write("  [CERTIFICATE]");
            writer.newLine();
            writeField(writer, "  ", "certificateNo", c.getCertificateNo());
            writeField(writer, "  ", "applicationId", c.getApplicationId());
            writeField(writer, "  ", "businessName", c.getBusinessName());
            writeField(writer, "  ", "ownerName", c.getOwnerName());
            writeField(writer, "  ", "territorialScope", c.getTerritorialScope().name());
            writeField(writer, "  ", "issueDate", c.getIssueDate().toString());
            writer.write("  [/CERTIFICATE]");
            writer.newLine();
        }
        writer.write("[/APPLICATION]");
        writer.newLine();
    }

    private static void writeField(BufferedWriter writer, String indent, String key, String value) throws IOException {
        // Pad the key so every '=' sits in the same column and values line up
        // vertically when the file is opened in Notepad. The parser trims
        // around '=', so padded and unpadded files both load fine.
        int width = indent.isEmpty() ? 24 : 18;
        String paddedKey = key + " ".repeat(Math.max(0, width - key.length()));
        writer.write(indent + paddedKey + "= " + encodeV2Field(value));
        writer.newLine();
    }

    private static String businessKindToken(Business business) {
        if (business instanceof SoleProprietorship) return "SOLE_PROPRIETORSHIP";
        if (business instanceof Partnership) return "PARTNERSHIP";
        if (business instanceof Corporation) return "CORPORATION";
        if (business instanceof Cooperative) return "COOPERATIVE";
        throw new DataStorageException("Unknown business type in database: " + business.getClass().getName());
    }

    private static Business businessFromToken(String token, String address, String activity, TerritorialScope scope) {
        return switch (token) {
            case "SOLE_PROPRIETORSHIP" -> new SoleProprietorship(address, activity, scope);
            case "PARTNERSHIP" -> new Partnership(address, activity, scope);
            case "CORPORATION" -> new Corporation(address, activity, scope);
            case "COOPERATIVE" -> new Cooperative(address, activity, scope);
            default -> throw new DataStorageException("Unknown business kind in data file: '" + token + "'");
        };
    }

    // ----- Loading (BufferedReader): dispatches on header v1 vs v2 -----

    private AppDatabase loadFromFile() {
        if (!Files.exists(file)) {
            AppDatabase fresh = new AppDatabase();
            saveToFile(fresh);
            return fresh;
        }
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (header == null || header.isBlank()) {
                // Zero-byte file (e.g. created by hand): treat as a fresh database.
                AppDatabase fresh = new AppDatabase();
                saveToFile(fresh);
                return fresh;
            }
            header = header.trim();
            if (HEADER_V1.equals(header)) {
                return parseV1(reader);
            }
            if (HEADER_V2.equals(header)) {
                return parseV2(reader);
            }
            throw new DataStorageException(
                    "The data file '" + file + "' is not a DTI text database (bad header '" + header + "'). "
                            + "Delete the file and restart the program to start fresh.");
        } catch (IOException e) {
            throw new DataStorageException(
                    "Could not read the data file '" + file + "'. "
                            + "The file may be corrupted — delete it and restart the program to start fresh.", e);
        }
    }

    // ----- v2 parser: block state machine over all lines -----

    private AppDatabase parseV2(BufferedReader reader) throws IOException {
        AppDatabase db = new AppDatabase();
        Map<String, User> usersById = new HashMap<>();
        Map<String, Application> applicationsById = new HashMap<>();

        Map<String, String> userFields = null;
        Map<String, String> applicationFields = null;
        Application currentApplication = null;
        Map<String, String> paymentFields = null;
        Map<String, String> certificateFields = null;

        int lineNumber = 1;
        for (String rawLine : reader.lines().toList()) {
            lineNumber++;
            String line = rawLine.trim();
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("===")) {
                continue;
            }
            try {
                if (line.startsWith("[USER:")) {
                    if (userFields != null) {
                        addUser(db, usersById, parseUserFields(userFields));
                    }
                    userFields = new LinkedHashMap<>();
                    userFields.put("_type", line.substring("[USER:".length(), line.length() - 1).trim());
                } else if (line.equals("[APPLICATION]")) {
                    if (userFields != null) {
                        addUser(db, usersById, parseUserFields(userFields));
                        userFields = null;
                    }
                    applicationFields = new LinkedHashMap<>();
                    currentApplication = null;
                    paymentFields = null;
                    certificateFields = null;
                } else if (line.equals("[/APPLICATION]")) {
                    if (paymentFields != null && currentApplication != null) {
                        currentApplication.addPayment(parsePaymentFields(paymentFields));
                        paymentFields = null;
                    }
                    if (certificateFields != null && currentApplication != null) {
                        currentApplication.addCertificate(parseCertificateFields(certificateFields));
                        certificateFields = null;
                    }
                    if (applicationFields != null && currentApplication == null) {
                        currentApplication = parseApplicationFields(applicationFields, usersById);
                        addApplication(db, applicationsById, currentApplication);
                    }
                    applicationFields = null;
                    currentApplication = null;
                } else if (line.equals("[PAYMENT]")) {
                    if (certificateFields != null && currentApplication != null) {
                        currentApplication.addCertificate(parseCertificateFields(certificateFields));
                        certificateFields = null;
                    }
                    if (applicationFields != null && currentApplication == null) {
                        currentApplication = parseApplicationFields(applicationFields, usersById);
                        addApplication(db, applicationsById, currentApplication);
                    }
                    paymentFields = new LinkedHashMap<>();
                } else if (line.equals("[/PAYMENT]")) {
                    if (paymentFields != null && currentApplication != null) {
                        currentApplication.addPayment(parsePaymentFields(paymentFields));
                    }
                    paymentFields = null;
                } else if (line.equals("[CERTIFICATE]")) {
                    if (paymentFields != null && currentApplication != null) {
                        currentApplication.addPayment(parsePaymentFields(paymentFields));
                        paymentFields = null;
                    }
                    if (applicationFields != null && currentApplication == null) {
                        currentApplication = parseApplicationFields(applicationFields, usersById);
                        addApplication(db, applicationsById, currentApplication);
                    }
                    certificateFields = new LinkedHashMap<>();
                } else if (line.equals("[/CERTIFICATE]")) {
                    if (certificateFields != null && currentApplication != null) {
                        currentApplication.addCertificate(parseCertificateFields(certificateFields));
                    }
                    certificateFields = null;
                } else {
                    int eq = line.indexOf('=');
                    if (eq < 0) {
                        throw new DataStorageException("Expected 'key = value' at line " + lineNumber + ": " + line);
                    }
                    String key = line.substring(0, eq).trim();
                    String value = decodeV2Field(line.substring(eq + 1).trim());
                    if (certificateFields != null) {
                        certificateFields.put(key, value);
                    } else if (paymentFields != null) {
                        paymentFields.put(key, value);
                    } else if (applicationFields != null) {
                        applicationFields.put(key, value);
                    } else if (userFields != null) {
                        userFields.put(key, value);
                    } else {
                        throw new DataStorageException("Field outside any block at line " + lineNumber + ": " + line);
                    }
                }
            } catch (DataStorageException e) {
                throw e;
            } catch (RuntimeException e) {
                throw corrupt(lineNumber, e);
            }
        }
        // EOF flush (tolerates a missing final [/APPLICATION] in a hand-edited file).
        if (paymentFields != null && currentApplication != null) {
            currentApplication.addPayment(parsePaymentFields(paymentFields));
        }
        if (certificateFields != null && currentApplication != null) {
            currentApplication.addCertificate(parseCertificateFields(certificateFields));
        }
        if (applicationFields != null && currentApplication == null) {
            addApplication(db, applicationsById, parseApplicationFields(applicationFields, usersById));
        }
        if (userFields != null) {
            addUser(db, usersById, parseUserFields(userFields));
        }
        return db;
    }

    private void addUser(AppDatabase db, Map<String, User> usersById, User user) {
        db.addUser(user);
        usersById.put(user.getUserId(), user);
    }

    private void addApplication(AppDatabase db, Map<String, Application> byId, Application application) {
        db.addApplication(application);
        byId.put(application.getApplicationId(), application);
    }

    private User parseUserFields(Map<String, String> f) {
        String type = required(f, "_type");
        return switch (type) {
            case "APPLICANT" -> new Applicant(
                    required(f, "userId"), required(f, "username"),
                    required(f, "passwordSalt"), required(f, "passwordHash"),
                    required(f, "fullName"), required(f, "residentialAddress"),
                    LocalDate.parse(required(f, "birthDate")),
                    required(f, "citizenship"), required(f, "tin"));
            case "STAFF" -> new DTIStaff(
                    required(f, "userId"), required(f, "username"),
                    required(f, "passwordSalt"), required(f, "passwordHash"),
                    required(f, "employeeId"), required(f, "position"));
            default -> throw new DataStorageException("Unknown user type in data file: '" + type + "'");
        };
    }

    private Application parseApplicationFields(Map<String, String> f, Map<String, User> usersById) {
        String applicationId = required(f, "applicationId");
        User applicantUser = usersById.get(required(f, "applicantUserId"));
        if (!(applicantUser instanceof Applicant applicant)) {
            throw new DataStorageException("Application " + applicationId + " references unknown applicant '" + f.get("applicantUserId") + "'");
        }
        Business business = businessFromToken(required(f, "businessKind"),
                required(f, "businessAddress"), required(f, "businessActivity"),
                TerritorialScope.valueOf(required(f, "territorialScope")));
        LocalDate submitted = LocalDate.parse(required(f, "dateSubmitted"));
        ApplicationStatus status = ApplicationStatus.valueOf(required(f, "status"));
        int nameCount = Integer.parseInt(required(f, "proposedNameCount"));
        List<String> names = new ArrayList<>();
        for (int i = 1; i <= nameCount; i++) {
            names.add(required(f, "proposedName" + i));
        }

        Application application = new Application(applicationId, applicant, business, names, submitted);
        switch (status) {
            case PENDING -> {
                // Nothing decided yet.
            }
            case APPROVED -> application.approve(
                    requireStaff(usersById, f.get("reviewerUserId"), applicationId),
                    required(f, "registeredBusinessName"),
                    LocalDate.parse(required(f, "dateDecided")));
            case REJECTED -> application.reject(
                    requireStaff(usersById, f.get("reviewerUserId"), applicationId),
                    required(f, "rejectionReason"),
                    LocalDate.parse(required(f, "dateDecided")));
        }
        return application;
    }

    private Payment parsePaymentFields(Map<String, String> f) {
        return Payment.restore(
                required(f, "paymentId"), required(f, "applicationId"),
                PaymentPurpose.valueOf(required(f, "purpose")),
                Double.parseDouble(required(f, "baseFee")),
                Double.parseDouble(required(f, "lateFee")),
                PaymentMethod.valueOf(required(f, "method")),
                f.get("paymentDate") == null ? null : LocalDate.parse(f.get("paymentDate")),
                f.get("referenceNo"),
                Boolean.parseBoolean(required(f, "paid")));
    }

    private Certificate parseCertificateFields(Map<String, String> f) {
        return new Certificate(
                required(f, "certificateNo"), required(f, "applicationId"),
                required(f, "businessName"), required(f, "ownerName"),
                TerritorialScope.valueOf(required(f, "territorialScope")),
                LocalDate.parse(required(f, "issueDate")));
    }

    private static String required(Map<String, String> f, String key) {
        String value = f.get(key);
        if (value == null) {
            throw new DataStorageException("Missing required field '" + key + "' in data file.");
        }
        return value;
    }

    private DTIStaff requireStaff(Map<String, User> usersById, String userId, String applicationId) {
        User user = userId == null ? null : usersById.get(userId);
        if (!(user instanceof DTIStaff staff)) {
            throw new DataStorageException("Application " + applicationId + " references unknown staff reviewer '" + userId + "'");
        }
        return staff;
    }

    private DataStorageException corrupt(int lineNumber, RuntimeException cause) {
        return new DataStorageException(
                "Corrupted data at line " + lineNumber + " of '" + file + "': " + cause.getMessage()
                        + ". Delete the file and restart the program to start fresh.", cause);
    }

    // ----- v1 parser (legacy one-line pipe records) -----

    private AppDatabase parseV1(BufferedReader reader) throws IOException {
        AppDatabase db = new AppDatabase();
        Map<String, User> usersById = new HashMap<>();
        Map<String, Application> applicationsById = new HashMap<>();

        String line;
        int lineNumber = 1;
        while ((line = reader.readLine()) != null) {
            lineNumber++;
            if (line.isBlank()) {
                continue;
            }
            try {
                List<String> f = splitPipeFields(line);
                switch (f.get(0)) {
                    case "USER" -> addUser(db, usersById, parseUserPipe(f));
                    case "APPLICATION" -> addApplication(db, applicationsById, parseApplicationPipe(f, usersById));
                    case "PAYMENT" -> {
                        Payment payment = parsePaymentPipe(f);
                        Application owner = applicationsById.get(payment.getApplicationId());
                        if (owner == null) {
                            throw new DataStorageException("Payment references unknown application " + payment.getApplicationId());
                        }
                        owner.addPayment(payment);
                    }
                    case "CERTIFICATE" -> {
                        Certificate certificate = parseCertificatePipe(f);
                        Application owner = applicationsById.get(certificate.getApplicationId());
                        if (owner == null) {
                            throw new DataStorageException("Certificate references unknown application " + certificate.getApplicationId());
                        }
                        owner.addCertificate(certificate);
                    }
                    default -> throw new DataStorageException("Unknown record type '" + f.get(0) + "' at line " + lineNumber);
                }
            } catch (DataStorageException e) {
                throw e;
            } catch (RuntimeException e) {
                throw corrupt(lineNumber, e);
            }
        }
        return db;
    }

    private User parseUserPipe(List<String> f) {
        String type = f.get(1);
        String userId = f.get(2), username = f.get(3), salt = f.get(4), hash = f.get(5);
        return switch (type) {
            case "APPLICANT" -> new Applicant(userId, username, salt, hash,
                    f.get(6), f.get(7), LocalDate.parse(f.get(8)), f.get(9), f.get(10));
            case "STAFF" -> new DTIStaff(userId, username, salt, hash, f.get(6), f.get(7));
            default -> throw new DataStorageException("Unknown user type in data file: '" + type + "'");
        };
    }

    private Application parseApplicationPipe(List<String> f, Map<String, User> usersById) {
        String applicationId = f.get(1);
        User applicantUser = usersById.get(f.get(2));
        if (!(applicantUser instanceof Applicant applicant)) {
            throw new DataStorageException("Application " + applicationId + " references unknown applicant '" + f.get(2) + "'");
        }
        Business business = businessFromToken(f.get(3), f.get(4), f.get(5), TerritorialScope.valueOf(f.get(6)));
        LocalDate submitted = LocalDate.parse(f.get(7));
        ApplicationStatus status = ApplicationStatus.valueOf(f.get(8));
        List<String> names = new ArrayList<>(f.subList(13, f.size()));

        Application application = new Application(applicationId, applicant, business, names, submitted);
        switch (status) {
            case PENDING -> {
                // Nothing decided yet.
            }
            case APPROVED -> application.approve(
                    requireStaff(usersById, f.get(9), applicationId), f.get(12), LocalDate.parse(f.get(11)));
            case REJECTED -> application.reject(
                    requireStaff(usersById, f.get(9), applicationId), f.get(10), LocalDate.parse(f.get(11)));
        }
        return application;
    }

    private Payment parsePaymentPipe(List<String> f) {
        // PAYMENT | applicationId | paymentId | purpose | baseFee | lateFee | method | date | reference | paid
        return Payment.restore(
                f.get(2), f.get(1),
                PaymentPurpose.valueOf(f.get(3)),
                Double.parseDouble(f.get(4)),
                Double.parseDouble(f.get(5)),
                PaymentMethod.valueOf(f.get(6)),
                f.get(7) == null ? null : LocalDate.parse(f.get(7)),
                f.get(8),
                Boolean.parseBoolean(f.get(9)));
    }

    private Certificate parseCertificatePipe(List<String> f) {
        return new Certificate(f.get(2), f.get(1), f.get(3), f.get(4),
                TerritorialScope.valueOf(f.get(5)), LocalDate.parse(f.get(6)));
    }

    // ----- v2 field encoding: '-' alone = null, '\-' = a real '-'; '\' '=' escaped -----

    private static String encodeV2Field(String value) {
        if (value == null) {
            return "-";
        }
        StringBuilder sb = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            // Note: '=' needs no escaping - the parser splits a line on its FIRST '='.
            // (Decoding still accepts the old \= form for compatibility.)
            switch (c) {
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                default -> sb.append(c);
            }
        }
        String encoded = sb.toString();
        return encoded.equals("-") ? "\\-" : encoded;
    }

    private static String decodeV2Field(String raw) {
        if (raw.equals("-")) {
            return null;
        }
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '\\' && i + 1 < raw.length()) {
                char next = raw.charAt(++i);
                switch (next) {
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case '=' -> sb.append('=');
                    case '-' -> sb.append('-');
                    case '\\' -> sb.append('\\');
                    default -> sb.append(next);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    // ----- v1 field splitting: '|' separator, '\' escape char, null = \0 -----

    private static List<String> splitPipeFields(String line) {
        List<String> rawFields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '\\' && i + 1 < line.length()) {
                current.append(c).append(line.charAt(i + 1));
                i++;
            } else if (c == '|') {
                rawFields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        rawFields.add(current.toString());

        List<String> fields = new ArrayList<>(rawFields.size());
        for (String raw : rawFields) {
            fields.add(raw.equals(NULL_TOKEN_V1) ? null : unescapePipe(raw));
        }
        return fields;
    }

    private static String unescapePipe(String raw) {
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '\\' && i + 1 < raw.length()) {
                char next = raw.charAt(++i);
                switch (next) {
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case '|' -> sb.append('|');
                    case '\\' -> sb.append('\\');
                    default -> sb.append(next);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
