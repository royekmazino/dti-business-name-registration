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
import java.util.List;
import java.util.Map;

/**
 * Loads and saves the {@link AppDatabase} as a plain-text file using
 * {@link BufferedWriter} / {@link BufferedReader} — the simple file-based
 * database for this coursework (no MySQL yet, no serialization).
 *
 * <p>File format (one record per line, fields separated by {@code |}):
 * <pre>
 * DTI-DATA-v1
 * USER|APPLICANT|userId|username|salt|hash|fullName|address|birthDate|citizenship|tin
 * USER|STAFF|userId|username|salt|hash|employeeId|position
 * APPLICATION|id|applicantUserId|kind|address|activity|scope|submitted|status|
 *             reviewerUserId|reason|decidedDate|registeredName|name1|name2|...
 * PAYMENT|applicationId|paymentId|purpose|baseFee|lateFee|method|date|reference|paid
 * CERTIFICATE|applicationId|certNo|businessName|ownerName|scope|issueDate
 * </pre>
 * Field values are escaped ({@code \|} for a pipe, {@code \\} for a backslash,
 * {@code \n} for a newline) and a null value is written as {@code \0}, so any
 * user-typed text survives the round trip. You can open the file in Notepad
 * and read your accounts/applications as plain text.</p>
 *
 * <p>Where is the file? {@link #resolveDefaultFile()}: a {@code dti.data.file}
 * system property wins; otherwise the {@code data} folder of the project
 * (found by walking up from the launch folder looking for {@code pom.xml},
 * so launching from a subfolder still finds the same file); otherwise a
 * stable folder under the user's home directory. This fixes accounts
 * "disappearing" when the app was relaunched from a different folder.</p>
 *
 * <p>One shared {@code DataStore} instance is used by all services (created
 * once in {@code MainApp}): {@link #getDatabase()} loads once and caches,
 * {@link #save()} writes the current copy back to disk after every change.
 * Passwords are only ever in the file as salted hashes (see PasswordUtil).</p>
 */
public class DataStore {

    /** Default location of the text data file (see class Javadoc for how it is resolved). */
    public static final Path DEFAULT_FILE = resolveDefaultFile();

    private static final String HEADER = "DTI-DATA-v1";
    private static final String NULL_TOKEN = "\\0";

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

    // ----- Saving (BufferedWriter) -----

    private void saveToFile(AppDatabase toSave) {
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
                writer.write(HEADER);
                writer.newLine();
                for (User user : toSave.getUsers()) {
                    writer.write(userToLine(user));
                    writer.newLine();
                }
                for (Application application : toSave.getApplications()) {
                    writer.write(applicationToLine(application));
                    writer.newLine();
                    for (Payment payment : application.getPayments()) {
                        writer.write(paymentToLine(payment));
                        writer.newLine();
                    }
                    for (Certificate certificate : application.getCertificates()) {
                        writer.write(certificateToLine(certificate));
                        writer.newLine();
                    }
                }
            }
        } catch (IOException e) {
            throw new DataStorageException(
                    "Could not save data to '" + file + "'. Check that the folder is writable.", e);
        }
    }

    private String userToLine(User user) {
        List<String> f = new ArrayList<>();
        f.add("USER");
        if (user instanceof Applicant a) {
            f.add("APPLICANT");
            f.add(a.getUserId()); f.add(a.getUsername());
            // salt/hash are private in User (no getters) - read via serialization-free accessors below
            f.add(userSalt(user)); f.add(userHash(user));
            f.add(a.getFullName()); f.add(a.getResidentialAddress());
            f.add(a.getBirthDate().toString()); f.add(a.getCitizenship()); f.add(a.getTin());
        } else if (user instanceof DTIStaff s) {
            f.add("STAFF");
            f.add(s.getUserId()); f.add(s.getUsername());
            f.add(userSalt(user)); f.add(userHash(user));
            f.add(s.getEmployeeId()); f.add(s.getPosition());
        } else {
            throw new DataStorageException("Unknown user type in database: " + user.getClass().getName());
        }
        return joinFields(f);
    }

    private String applicationToLine(Application app) {
        Business business = app.getBusiness();
        List<String> f = new ArrayList<>();
        f.add("APPLICATION");
        f.add(app.getApplicationId());
        f.add(app.getApplicant().getUserId());
        f.add(businessKindToken(business));
        f.add(business.getBusinessAddress());
        f.add(business.getBusinessActivity());
        f.add(business.getTerritorialScope().name());
        f.add(app.getDateSubmitted().toString());
        f.add(app.getStatus().name());
        f.add(app.getReviewer() == null ? null : app.getReviewer().getUserId());
        f.add(app.getRejectionReason());
        f.add(app.getDateDecided() == null ? null : app.getDateDecided().toString());
        f.add(business.getRegisteredBusinessName());
        f.addAll(app.getProposedNames());
        return joinFields(f);
    }

    private String paymentToLine(Payment p) {
        List<String> f = new ArrayList<>();
        f.add("PAYMENT");
        f.add(p.getApplicationId());
        f.add(p.getPaymentId());
        f.add(p.getPurpose().name());
        f.add(Double.toString(p.getBaseFee()));
        f.add(Double.toString(p.getLateFee()));
        f.add(p.getMethod().name());
        f.add(p.getPaymentDate() == null ? null : p.getPaymentDate().toString());
        f.add(p.getReferenceNo());
        f.add(Boolean.toString(p.isPaid()));
        return joinFields(f);
    }

    private String certificateToLine(Certificate c) {
        List<String> f = new ArrayList<>();
        f.add("CERTIFICATE");
        f.add(c.getApplicationId());
        f.add(c.getCertificateNo());
        f.add(c.getBusinessName());
        f.add(c.getOwnerName());
        f.add(c.getTerritorialScope().name());
        f.add(c.getIssueDate().toString());
        return joinFields(f);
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

    // User salt/hash have no public getters by design (encapsulation).
    // Storage is the one place that must persist them, so User exposes
    // package-internal accessors named for this purpose (see User.java).
    private static String userSalt(User user) {
        return user.getPasswordSaltForStorage();
    }

    private static String userHash(User user) {
        return user.getPasswordHashForStorage();
    }

    // ----- Loading (BufferedReader) -----

    private AppDatabase loadFromFile() {
        if (!Files.exists(file)) {
            AppDatabase fresh = new AppDatabase();
            saveToFile(fresh);
            return fresh;
        }
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return parse(reader);
        } catch (IOException e) {
            throw new DataStorageException(
                    "Could not read the data file '" + file + "'. "
                            + "The file may be corrupted — delete it and restart the program to start fresh.", e);
        }
    }

    private AppDatabase parse(BufferedReader reader) throws IOException {
        AppDatabase db = new AppDatabase();
        Map<String, User> usersById = new HashMap<>();
        Map<String, Application> applicationsById = new HashMap<>();

        String header = reader.readLine();
        if (header == null || !header.trim().equals(HEADER)) {
            throw new DataStorageException(
                    "The data file '" + file + "' is not a DTI text database (bad header). "
                            + "Delete the file and restart the program to start fresh.");
        }

        String line;
        int lineNumber = 1;
        while ((line = reader.readLine()) != null) {
            lineNumber++;
            if (line.isBlank()) {
                continue;
            }
            try {
                List<String> f = splitFields(line);
                switch (f.get(0)) {
                    case "USER" -> {
                        User user = parseUser(f);
                        db.addUser(user);
                        usersById.put(user.getUserId(), user);
                    }
                    case "APPLICATION" -> {
                        Application application = parseApplication(f, usersById);
                        db.addApplication(application);
                        applicationsById.put(application.getApplicationId(), application);
                    }
                    case "PAYMENT" -> {
                        Payment payment = parsePayment(f);
                        Application owner = applicationsById.get(payment.getApplicationId());
                        if (owner == null) {
                            throw new DataStorageException("Payment references unknown application " + payment.getApplicationId());
                        }
                        owner.addPayment(payment);
                    }
                    case "CERTIFICATE" -> {
                        Certificate certificate = parseCertificate(f);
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
                throw new DataStorageException(
                        "Corrupted data at line " + lineNumber + " of '" + file + "': " + e.getMessage()
                                + ". Delete the file and restart the program to start fresh.", e);
            }
        }
        return db;
    }

    private User parseUser(List<String> f) {
        // USER | type | userId | username | salt | hash | ...
        String type = f.get(1);
        String userId = f.get(2), username = f.get(3), salt = f.get(4), hash = f.get(5);
        return switch (type) {
            case "APPLICANT" -> new Applicant(userId, username, salt, hash,
                    f.get(6), f.get(7), LocalDate.parse(f.get(8)), f.get(9), f.get(10));
            case "STAFF" -> new DTIStaff(userId, username, salt, hash, f.get(6), f.get(7));
            default -> throw new DataStorageException("Unknown user type in data file: '" + type + "'");
        };
    }

    private Application parseApplication(List<String> f, Map<String, User> usersById) {
        // APPLICATION | id | applicantUserId | kind | address | activity | scope |
        //             submitted | status | reviewerUserId | reason | decided | registeredName | names...
        String applicationId = f.get(1);
        User applicantUser = usersById.get(f.get(2));
        if (!(applicantUser instanceof Applicant applicant)) {
            throw new DataStorageException("Application " + applicationId + " references unknown applicant '" + f.get(2) + "'");
        }
        Business business = businessFromToken(f.get(3), f.get(4), f.get(5), TerritorialScope.valueOf(f.get(6)));
        LocalDate submitted = LocalDate.parse(f.get(7));
        ApplicationStatus status = ApplicationStatus.valueOf(f.get(8));
        String reviewerId = f.get(9);
        String reason = f.get(10);
        String decidedText = f.get(11);
        String registeredName = f.get(12);
        List<String> names = new ArrayList<>(f.subList(13, f.size()));

        Application application = new Application(applicationId, applicant, business, names, submitted);
        switch (status) {
            case PENDING -> {
                // Nothing decided yet: reviewer/reason/date/name all stay null/empty.
            }
            case APPROVED -> {
                DTIStaff reviewer = requireStaff(usersById, reviewerId, applicationId);
                application.approve(reviewer, registeredName, LocalDate.parse(decidedText));
            }
            case REJECTED -> {
                DTIStaff reviewer = requireStaff(usersById, reviewerId, applicationId);
                application.reject(reviewer, reason, LocalDate.parse(decidedText));
            }
        }
        return application;
    }

    private DTIStaff requireStaff(Map<String, User> usersById, String userId, String applicationId) {
        User user = userId == null ? null : usersById.get(userId);
        if (!(user instanceof DTIStaff staff)) {
            throw new DataStorageException("Application " + applicationId + " references unknown staff reviewer '" + userId + "'");
        }
        return staff;
    }

    private Payment parsePayment(List<String> f) {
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

    private Certificate parseCertificate(List<String> f) {
        // CERTIFICATE | applicationId | certNo | businessName | ownerName | scope | issueDate
        return new Certificate(f.get(2), f.get(1), f.get(3), f.get(4),
                TerritorialScope.valueOf(f.get(5)), LocalDate.parse(f.get(6)));
    }

    // ----- Field escaping: '|' separator, '\' escape char, null = \0 -----

    private static String joinFields(List<String> fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) {
                sb.append('|');
            }
            sb.append(fields.get(i) == null ? NULL_TOKEN : escape(fields.get(i)));
        }
        return sb.toString();
    }

    private static String escape(String value) {
        StringBuilder sb = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '\\' -> sb.append("\\\\");
                case '|' -> sb.append("\\|");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Splits a line on unescaped '|', then unescapes each field (\0 → null). */
    private static List<String> splitFields(String line) {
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
            fields.add(raw.equals(NULL_TOKEN) ? null : unescape(raw));
        }
        return fields;
    }

    private static String unescape(String raw) {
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
