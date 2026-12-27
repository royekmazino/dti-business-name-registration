package com.dti.registration.ui;

import com.dti.registration.data.DataStore;
import com.dti.registration.data.DataStorageException;
import com.dti.registration.model.Applicant;
import com.dti.registration.model.Business;
// NOTE: com.dti.registration.model.Application is intentionally NOT imported here.
// This class extends javafx.application.Application, and the fully-qualified
// model type is used in method signatures below to avoid the name clash.
import com.dti.registration.model.DTIStaff;
import com.dti.registration.network.DTIClient;
import com.dti.registration.network.NetworkSettings;
import com.dti.registration.network.RemoteApplicationService;
import com.dti.registration.network.RemoteAuthService;
import com.dti.registration.network.RemotePaymentService;
import com.dti.registration.network.RemoteReviewService;
import com.dti.registration.service.ApplicationService;
import com.dti.registration.service.AuthService;
import com.dti.registration.service.LocalApplicationService;
import com.dti.registration.service.LocalAuthService;
import com.dti.registration.service.LocalPaymentService;
import com.dti.registration.service.LocalReviewService;
import com.dti.registration.service.PaymentService;
import com.dti.registration.service.ReviewService;
import com.dti.registration.service.ValidationException;
import com.dti.registration.ui.applicant.ApplicationFormView;
import com.dti.registration.ui.applicant.ApplicationStatusView;
import com.dti.registration.ui.applicant.ApplicantDashboardView;
import com.dti.registration.ui.applicant.BusinessTypeSelectionView;
import com.dti.registration.ui.applicant.CertificateView;
import com.dti.registration.ui.applicant.CertificatesView;
import com.dti.registration.ui.applicant.PaymentView;
import com.dti.registration.ui.applicant.RenewalView;
import com.dti.registration.ui.components.UiHelper;
import com.dti.registration.ui.staff.StaffApplicationsView;
import com.dti.registration.ui.staff.StaffReviewView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Entry point of the DTI Business Name Registration System.
 *
 * <p>Run with {@code mvn javafx:run}. Architecture in one paragraph:
 * this class owns the single shared {@link DataStore} and the four services,
 * keeps the JavaFX {@link Stage}, and provides one {@code showXxx(...)}
 * navigation method per screen. Views never create services themselves —
 * they receive this app and call the service methods, which is what keeps
 * the UI layer thin and the business rules testable without a window.</p>
 *
 * <p>There is NO FXML anywhere: every screen is built in code and styled by
 * the single external stylesheet {@code /css/styles.css}.</p>
 */
public class MainApp extends Application {

    private Stage stage;
    private Scene scene;

    private final Session session = new Session();

    // Local mode: one shared DataStore -> all services work on the same in-memory database.
    private AuthService localAuthService;
    private ApplicationService localApplicationService;
    private PaymentService localPaymentService;
    private ReviewService localReviewService;

    // Current services used by the views: local impls, or remote impls after
    // a successful "Connect to server" on the login screen (networking addition).
    private AuthService authService;
    private ApplicationService applicationService;
    private PaymentService paymentService;
    private ReviewService reviewService;
    private DTIClient remoteClient;
    private String startupConnectionError;

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;

        try {
            DataStore dataStore = new DataStore();
            this.localAuthService = new LocalAuthService(dataStore);   // also seeds the sample staff account
            this.localApplicationService = new LocalApplicationService(dataStore);
            this.localPaymentService = new LocalPaymentService(dataStore);
            this.localReviewService = new LocalReviewService(dataStore);
            useLocalServices();
        } catch (DataStorageException e) {
            UiHelper.showError("Cannot start the program", e.getMessage());
            return;
        }

        // Demo convenience: connect to the server configured in NetworkSettings.
        // On failure, stay in local mode and let the login screen explain why.
        if (NetworkSettings.AUTO_CONNECT) {
            try {
                connectToServer(NetworkSettings.SERVER_IP, NetworkSettings.SERVER_PORT);
            } catch (ValidationException e) {
                startupConnectionError = e.getMessage();
            }
        }

        stage.setTitle("DTI Business Name Registration System");
        scene = new Scene(new LoginView(this), 1280, 800);
        String css = getClass().getResource("/css/styles.css") != null
                ? getClass().getResource("/css/styles.css").toExternalForm()
                : null;
        if (css != null) {
            scene.getStylesheets().add(css);
        }
        stage.setScene(scene);
        stage.setMinWidth(1024);
        stage.setMinHeight(640);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }

    // ----- Navigation: one show-method per screen -----

    public void showLogin() {
        setRoot(new LoginView(this));
    }

    public void showRegister() {
        setRoot(new RegisterView(this));
    }

    // Logged-in screens are content views wrapped in the sidebar shell here,
    // so each view class only has to build its own page content.

    public void showApplicantDashboard(Applicant applicant) {
        setRoot(new MainLayout(this, applicant, MainLayout.KEY_DASHBOARD,
                new ApplicantDashboardView(this, applicant)));
    }

    public void showBusinessTypeSelection(Applicant applicant) {
        setRoot(new MainLayout(this, applicant, MainLayout.KEY_NEW_APPLICATION,
                new BusinessTypeSelectionView(this, applicant)));
    }

    public void showApplicationForm(Applicant applicant, Business business) {
        setRoot(new MainLayout(this, applicant, MainLayout.KEY_NEW_APPLICATION,
                new ApplicationFormView(this, applicant, business)));
    }

    public void showPayment(Applicant applicant, com.dti.registration.model.Application application) {
        setRoot(new MainLayout(this, applicant, MainLayout.KEY_MY_APPLICATIONS,
                new PaymentView(this, applicant, application)));
    }

    public void showApplicationStatus(Applicant applicant) {
        setRoot(new MainLayout(this, applicant, MainLayout.KEY_MY_APPLICATIONS,
                new ApplicationStatusView(this, applicant)));
    }

    /** Application status focused on one application (used after paying). */
    public void showApplicationStatus(Applicant applicant, String focusApplicationId) {
        setRoot(new MainLayout(this, applicant, MainLayout.KEY_MY_APPLICATIONS,
                new ApplicationStatusView(this, applicant, focusApplicationId)));
    }

    public void showCertificates(Applicant applicant) {
        setRoot(new MainLayout(this, applicant, MainLayout.KEY_MY_CERTIFICATES,
                new CertificatesView(this, applicant)));
    }

    public void showCertificate(Applicant applicant, com.dti.registration.model.Application application) {
        setRoot(new MainLayout(this, applicant, MainLayout.KEY_MY_CERTIFICATES,
                new CertificateView(this, applicant, application)));
    }

    public void showRenewal(Applicant applicant, com.dti.registration.model.Application application) {
        setRoot(new MainLayout(this, applicant, MainLayout.KEY_MY_CERTIFICATES,
                new RenewalView(this, applicant, application)));
    }

    public void showStaffApplications(DTIStaff staff) {
        setRoot(new MainLayout(this, staff, MainLayout.KEY_STAFF_APPLICATIONS,
                new StaffApplicationsView(this, staff)));
    }

    public void showStaffReview(DTIStaff staff, com.dti.registration.model.Application application) {
        setRoot(new MainLayout(this, staff, MainLayout.KEY_STAFF_APPLICATIONS,
                new StaffReviewView(this, staff, application)));
    }

    private void setRoot(javafx.scene.Parent root) {
        if (scene == null) {
            scene = new Scene(root, 1280, 800);
            stage.setScene(scene);
        } else {
            scene.setRoot(root);
        }
    }

    // ----- Local / remote (server) mode switching -----

    /** Switches all current services back to the single-device local implementations. */
    public void useLocalServices() {
        this.authService = localAuthService;
        this.applicationService = localApplicationService;
        this.paymentService = localPaymentService;
        this.reviewService = localReviewService;
        this.remoteClient = null;
    }

    /**
     * Connects to a {@code DTIServer} (see the {@code network} package) and swaps
     * the current services to their remote implementations. The connection is
     * tested with a ping first; on failure a friendly {@link ValidationException}
     * is thrown and the app stays in local mode.
     */
    public void connectToServer(String host, int port) {
        DTIClient client = new DTIClient(host, port);
        client.ping();   // throws ValidationException if the server is unreachable
        this.remoteClient = client;
        this.authService = new RemoteAuthService(client);
        this.applicationService = new RemoteApplicationService(client);
        this.paymentService = new RemotePaymentService(client);
        this.reviewService = new RemoteReviewService(client);
        this.startupConnectionError = null;
    }

    public boolean isRemoteConnected() {
        return remoteClient != null;
    }

    /** @return why auto-connect failed at startup, or {@code null} if it was not needed/succeeded */
    public String getStartupConnectionError() {
        return startupConnectionError;
    }

    /** @return a short description of the current mode, for status labels */
    public String getConnectionDescription() {
        return remoteClient == null
                ? "Single-device (local) mode"
                : "Connected to server " + remoteClient.getHost() + ":" + remoteClient.getPort();
    }

    // ----- Accessors used by the views -----

    public Session getSession() {
        return session;
    }

    public AuthService getAuthService() {
        return authService;
    }

    public ApplicationService getApplicationService() {
        return applicationService;
    }

    public PaymentService getPaymentService() {
        return paymentService;
    }

    public ReviewService getReviewService() {
        return reviewService;
    }
}
