package com.dti.registration.ui;

import com.dti.registration.data.DataStore;
import com.dti.registration.data.DataStorageException;
import com.dti.registration.model.Applicant;
import com.dti.registration.model.Business;
import com.dti.registration.model.DTIStaff;
import com.dti.registration.model.User;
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

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.plaf.metal.MetalLookAndFeel;
import javax.swing.plaf.metal.OceanTheme;
import java.awt.Font;

/**
 * Entry point of the DTI Business Name Registration System.
 *
 * <p>Run with {@code mvn compile exec:java} or NetBeans "Run Project".
 * This class owns the shared {@link DataStore}, the four services, and the
 * navigation methods. The windows themselves are the NetBeans JFrame Forms
 * {@link LoginFrame} and {@link MainFrame}; the inner screens are JPanels
 * placed inside MainFrame's content area.</p>
 */
public class MainApp {

    private LoginFrame loginFrame;
    private MainFrame mainFrame;

    private final Session session = new Session();

    // Local mode: one shared DataStore -> all services work on the same in-memory database.
    private AuthService localAuthService;
    private ApplicationService localApplicationService;
    private PaymentService localPaymentService;
    private ReviewService localReviewService;

    // Current services used by the views: local impls, or remote impls after
    // a successful "Connect to server" on the login screen.
    private AuthService authService;
    private ApplicationService applicationService;
    private PaymentService paymentService;
    private ReviewService reviewService;
    private DTIClient remoteClient;
    private String startupConnectionError;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainApp().start());
    }

    public void start() {
        configureLookAndFeel();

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

        showLogin();
    }

    /** Selects the classic Metal/Ocean Swing look and plain system fonts. */
    private static void configureLookAndFeel() {
        try {
            MetalLookAndFeel.setCurrentTheme(new OceanTheme());
            UIManager.setLookAndFeel(new MetalLookAndFeel());
        } catch (Exception ignored) {
            // Fall back to the default cross-platform look and feel.
        }
        Font base = new Font("Tahoma", Font.PLAIN, 12);
        Font bold = base.deriveFont(Font.BOLD);
        String[] baseKeys = {
                "Label.font", "RadioButton.font", "CheckBox.font", "ToggleButton.font",
                "TextField.font", "PasswordField.font", "TextArea.font", "TextPane.font",
                "ComboBox.font", "Table.font", "TableHeader.font", "TitledBorder.font",
                "ToolTip.font", "OptionPane.messageFont", "OptionPane.buttonFont"
        };
        for (String key : baseKeys) {
            UIManager.put(key, base);
        }
        UIManager.put("Button.font", bold);
        UIManager.put("TableHeader.font", bold);
        UIManager.put("TitledBorder.font", base.deriveFont(Font.BOLD, 11f));
    }

    // ----- Navigation -----

    public void showLogin() {
        if (mainFrame != null) {
            mainFrame.dispose();
            mainFrame = null;
        }
        if (loginFrame != null) {
            loginFrame.dispose();
            loginFrame = null;
        }
        loginFrame = new LoginFrame(this);
        loginFrame.setLocationRelativeTo(null);
        loginFrame.setVisible(true);
    }

    public void showRegister() {
        if (loginFrame == null || !loginFrame.isDisplayable()) {
            if (loginFrame != null) {
                loginFrame.dispose();
            }
            loginFrame = new LoginFrame(this);
            loginFrame.setLocationRelativeTo(null);
            loginFrame.setVisible(true);
        }
        loginFrame.showRegisterView(new RegisterView(this));
    }

    // Logged-in screens are placed inside MainFrame's content area.

    public void showApplicantDashboard(Applicant applicant) {
        showMain(applicant, MainFrame.KEY_DASHBOARD, new ApplicantDashboardView(this, applicant));
    }

    public void showBusinessTypeSelection(Applicant applicant) {
        showMain(applicant, MainFrame.KEY_NEW_APPLICATION, new BusinessTypeSelectionView(this, applicant));
    }

    public void showApplicationForm(Applicant applicant, Business business) {
        showMain(applicant, MainFrame.KEY_NEW_APPLICATION, new ApplicationFormView(this, applicant, business));
    }

    public void showPayment(Applicant applicant, com.dti.registration.model.Application application) {
        showMain(applicant, MainFrame.KEY_MY_APPLICATIONS, new PaymentView(this, applicant, application));
    }

    public void showApplicationStatus(Applicant applicant) {
        showMain(applicant, MainFrame.KEY_MY_APPLICATIONS, new ApplicationStatusView(this, applicant));
    }

    /** Application status focused on one application (used after paying). */
    public void showApplicationStatus(Applicant applicant, String focusApplicationId) {
        showMain(applicant, MainFrame.KEY_MY_APPLICATIONS,
                new ApplicationStatusView(this, applicant, focusApplicationId));
    }

    public void showCertificates(Applicant applicant) {
        showMain(applicant, MainFrame.KEY_MY_CERTIFICATES, new CertificatesView(this, applicant));
    }

    public void showCertificate(Applicant applicant, com.dti.registration.model.Application application) {
        showMain(applicant, MainFrame.KEY_MY_CERTIFICATES, new CertificateView(this, applicant, application));
    }

    public void showRenewal(Applicant applicant, com.dti.registration.model.Application application) {
        showMain(applicant, MainFrame.KEY_MY_CERTIFICATES, new RenewalView(this, applicant, application));
    }

    public void showStaffApplications(DTIStaff staff) {
        showMain(staff, MainFrame.KEY_STAFF_APPLICATIONS, new StaffApplicationsView(this, staff));
    }

    /** Staff review is shown beside the applications table, focused on one row. */
    public void showStaffReview(DTIStaff staff, com.dti.registration.model.Application application) {
        showMain(staff, MainFrame.KEY_STAFF_APPLICATIONS,
                new StaffApplicationsView(this, staff, application.getApplicationId()));
    }

    private void showMain(User user, String activeKey, JComponent content) {
        if (loginFrame != null) {
            loginFrame.dispose();
            loginFrame = null;
        }
        if (mainFrame == null || !mainFrame.isDisplayable()) {
            mainFrame = new MainFrame(this, user, activeKey, content);
            mainFrame.setLocationRelativeTo(null);
            mainFrame.setVisible(true);
        } else {
            mainFrame.showContent(activeKey, content);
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
     * Connects to a {@code DTIServer} and swaps the current services to their
     * remote implementations. The connection is tested with a ping first; on
     * failure a friendly {@link ValidationException} is thrown and the app
     * stays in local mode.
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
