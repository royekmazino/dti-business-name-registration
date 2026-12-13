package com.dti.registration.network;

import com.dti.registration.data.DataStore;
import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.Business;
import com.dti.registration.model.DTIStaff;
import com.dti.registration.model.User;
import com.dti.registration.service.LocalApplicationService;
import com.dti.registration.service.LocalAuthService;
import com.dti.registration.service.LocalPaymentService;
import com.dti.registration.service.LocalReviewService;
import com.dti.registration.service.ValidationException;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The central server: owns the one authoritative database file and runs
 * the four LOCAL services, so every business rule exists in exactly one
 * place. Clients (applicant/admin devices) only send {@link Request}s.
 *
 * <p>Security model for this coursework demo: LOGIN issues a random session
 * token; every later request carries it. The server resolves the token to a
 * user and enforces roles itself — applicants can only submit/pay/renew
 * their OWN applications, only DTI staff (admin) accounts can list all
 * applications or approve/reject. Run this only on a trusted classroom LAN.</p>
 *
 * <p>Requests are processed one at a time ({@code synchronized} on a lock):
 * simplest correct choice for a demo, and it keeps the shared in-memory
 * database consistent without extra locking code. Start it with
 * {@link ServerMain}; tests construct it directly on port 0 (ephemeral).</p>
 */
public class DTIServer implements AutoCloseable {

    private final DataStore dataStore;
    private final LocalAuthService authService;
    private final LocalApplicationService applicationService;
    private final LocalPaymentService paymentService;
    private final LocalReviewService reviewService;

    private final ServerSocket serverSocket;
    private final Map<String, String> sessions = new ConcurrentHashMap<>(); // token -> username
    private final Object lock = new Object();
    private volatile boolean running;
    private Thread acceptThread;

    /**
     * @param dataStore the central storage (its file is THE database for all devices)
     * @param port      TCP port to listen on (0 = let the OS pick a free port, for tests)
     */
    public DTIServer(DataStore dataStore, int port) throws IOException {
        if (dataStore == null) {
            throw new IllegalArgumentException("DataStore must not be null.");
        }
        this.dataStore = dataStore;
        this.authService = new LocalAuthService(dataStore);   // seeds the sample staff account
        this.applicationService = new LocalApplicationService(dataStore);
        this.paymentService = new LocalPaymentService(dataStore);
        this.reviewService = new LocalReviewService(dataStore);
        this.serverSocket = new ServerSocket(port);
    }

    /** @return the actual port being listened on (useful when constructed with port 0) */
    public int getPort() {
        return serverSocket.getLocalPort();
    }

    /** Starts accepting connections on a background thread. */
    public void start() {
        if (running) {
            return;
        }
        running = true;
        acceptThread = new Thread(this::acceptLoop, "dti-server-accept");
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    @Override
    public void close() {
        running = false;
        try {
            serverSocket.close();
        } catch (IOException ignored) {
            // Closing an already-closed socket during shutdown is fine.
        }
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                Thread handler = new Thread(() -> handleClient(socket), "dti-server-client");
                handler.setDaemon(true);
                handler.start();
            } catch (IOException e) {
                if (running) {
                    System.out.println("[DTIServer] accept error: " + e.getMessage());
                }
                // else: socket closed by close() -> loop exits
            }
        }
    }

    private void handleClient(Socket socket) {
        try (socket) {
            // Read first here? No: the client creates its output stream first,
            // so this input stream unblocks as soon as the request arrives.
            ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
            Object incoming = in.readObject();
            if (!(incoming instanceof Request request)) {
                return;
            }
            Response response;
            synchronized (lock) {
                response = process(request);
            }
            ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
            out.writeObject(response);
            out.flush();
        } catch (IOException | ClassNotFoundException e) {
            System.out.println("[DTIServer] client error: " + e.getMessage());
        }
    }

    // ----- Request dispatch (called under lock) -----

    Response process(Request request) {
        try {
            return switch (request.getType()) {
                case PING -> Response.ok("pong");
                case REGISTER_APPLICANT -> Response.ok(authService.registerApplicant(
                        request.getUsername(), request.getPassword(), request.getFullName(),
                        request.getResidentialAddress(), request.getBirthDate(),
                        request.getCitizenship(), request.getTin()));
                case LOGIN -> login(request);
                case LOGOUT -> logout(request);
                case FIND_USER -> {
                    requireStaff(requireActor(request));
                    yield Response.ok(authService.findByUsername(request.getUsername()));
                }
                case SUBMIT_APPLICATION -> {
                    Applicant applicant = requireApplicant(requireActor(request));
                    Business business = request.getBusinessKind().create(
                            request.getBusinessAddress(), request.getBusinessActivity(),
                            request.getTerritorialScope());
                    yield Response.ok(applicationService.submitApplication(
                            applicant, business, request.getProposedNames()));
                }
                case NAME_CHECK -> {
                    requireActor(request);
                    yield Response.ok(applicationService.isNameAlreadyRegistered(
                            request.getNameToCheck(), request.getExcludeApplicationId()));
                }
                case LIST_MY_APPLICATIONS -> {
                    Applicant applicant = requireApplicant(requireActor(request));
                    yield Response.ok(applicationService.getApplicationsForApplicant(applicant));
                }
                case LIST_ALL_APPLICATIONS -> {
                    requireStaff(requireActor(request));
                    yield Response.ok(reviewService.getAllApplications());
                }
                case LIST_PENDING_APPLICATIONS -> {
                    requireStaff(requireActor(request));
                    yield Response.ok(reviewService.getPendingApplications());
                }
                case FIND_APPLICATION -> {
                    User actor = requireActor(request);
                    Application application = findApplicationOrThrow(request.getApplicationId());
                    requireOwnsOrStaff(actor, application);
                    yield Response.ok(application);
                }
                case PAY_INITIAL -> {
                    Applicant applicant = requireApplicant(requireActor(request));
                    Application application = findApplicationOrThrow(request.getApplicationId());
                    requireOwns(applicant, application);
                    yield Response.ok(paymentService.payInitial(application, request.getPaymentMethod()));
                }
                case RENEW_CERTIFICATE -> {
                    Applicant applicant = requireApplicant(requireActor(request));
                    Application application = findApplicationOrThrow(request.getApplicationId());
                    requireOwns(applicant, application);
                    yield Response.ok(paymentService.renewCertificate(application, request.getPaymentMethod()));
                }
                case APPROVE_APPLICATION -> {
                    DTIStaff staff = requireStaff(requireActor(request));
                    Application application = findApplicationOrThrow(request.getApplicationId());
                    yield Response.ok(reviewService.approve(application, staff, request.getApprovedName()));
                }
                case REJECT_APPLICATION -> {
                    DTIStaff staff = requireStaff(requireActor(request));
                    Application application = findApplicationOrThrow(request.getApplicationId());
                    reviewService.reject(application, staff, request.getReason());
                    yield Response.ok(null);
                }
            };
        } catch (ValidationException | IllegalArgumentException | IllegalStateException e) {
            return Response.error(e.getMessage());
        } catch (RuntimeException e) {
            e.printStackTrace();
            return Response.error("Server error: " + e.getMessage());
        }
    }

    private Response login(Request request) {
        User user = authService.login(request.getUsername(), request.getPassword());
        String token = UUID.randomUUID().toString();
        sessions.put(token, user.getUsername());
        return Response.okWithToken(user, token);
    }

    private Response logout(Request request) {
        User actor = requireActor(request);
        authService.logout(actor);
        sessions.remove(request.getSessionToken());
        return Response.ok(null);
    }

    // ----- Identity / authorization helpers (server-side only) -----

    private User requireActor(Request request) {
        String token = request.getSessionToken();
        String username = token == null ? null : sessions.get(token);
        User user = username == null ? null : authService.findByUsername(username);
        if (user == null) {
            throw new ValidationException("Your session has expired or you are not logged in. Please log in again.");
        }
        return user;
    }

    private Applicant requireApplicant(User actor) {
        if (!(actor instanceof Applicant applicant)) {
            throw new ValidationException("This action is for applicant accounts only. Please log in as an applicant.");
        }
        return applicant;
    }

    private DTIStaff requireStaff(User actor) {
        if (!(actor instanceof DTIStaff staff)) {
            throw new ValidationException("This action is for DTI admin accounts only. Please log in as DTI staff.");
        }
        return staff;
    }

    private Application findApplicationOrThrow(String applicationId) {
        Application application = applicationService.findApplicationById(applicationId);
        if (application == null) {
            throw new ValidationException("Application not found: " + applicationId);
        }
        return application;
    }

    private void requireOwns(Applicant applicant, Application application) {
        if (!application.getApplicant().getUserId().equals(applicant.getUserId())) {
            throw new ValidationException("You can only act on your own applications.");
        }
    }

    private void requireOwnsOrStaff(User actor, Application application) {
        if (actor instanceof DTIStaff) {
            return;
        }
        if (actor instanceof Applicant applicant) {
            requireOwns(applicant, application);
            return;
        }
        throw new ValidationException("You are not allowed to view this application.");
    }
}
