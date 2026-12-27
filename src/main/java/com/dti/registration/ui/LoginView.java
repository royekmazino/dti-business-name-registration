package com.dti.registration.ui;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.DTIStaff;
import com.dti.registration.model.User;
import com.dti.registration.network.NetworkSettings;
import com.dti.registration.service.AuthService;
import com.dti.registration.service.ValidationException;
import com.dti.registration.ui.components.UiHelper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Login screen — redesigned as a DTI portal page (rich branding, not minimalist):
 * a deep-blue brand panel with the official DTI logo on the left, and the
 * connection + login cards on a light panel on the right.
 *
 * <p>Two modes (unchanged behaviour):</p>
 * <ul>
 *   <li><b>Single-device (local)</b> — accounts/applications live on this device.</li>
 *   <li><b>Connect to server (network)</b> — talks to a {@code DTIServer} on
 *       another device; clicking Connect swaps the app's services to the remote
 *       implementations. Every screen after login works the same in both modes.</li>
 * </ul>
 */
public class LoginView extends HBox {

    private static final String MODE_LOCAL = "Single-device (local)";
    private static final String MODE_SERVER = "Connect to server (network)";

    private final MainApp app;
    private final ComboBox<String> modeCombo = new ComboBox<>();
    private final TextField hostField = UiHelper.textField("Server IP, e.g. 192.168.1.10");
    private final TextField portField = UiHelper.textField("5050");
    private final Button connectButton = UiHelper.primaryButton("Connect to server");
    private final Button disconnectButton = UiHelper.secondaryButton("Disconnect");
    private final Label connectionStatus = new Label();

    public LoginView(MainApp app) {
        this.app = app;
        getStyleClass().add("login-root");

        // ================= Left brand panel =================
        VBox brandContent = new VBox(13);
        brandContent.setPadding(new Insets(36, 34, 30, 34));

        Label agency = new Label("REPUBLIC OF THE PHILIPPINES");
        agency.getStyleClass().add("brand-agency");

        Label deptTitle = new Label("Department of Trade\nand Industry");
        deptTitle.getStyleClass().add("brand-title");
        deptTitle.setWrapText(true);

        Region divider = new Region();
        divider.getStyleClass().add("brand-divider");
        divider.setPrefWidth(76);
        divider.setPrefHeight(4);

        Label systemTitle = new Label("Business Name\nRegistration System");
        systemTitle.getStyleClass().add("brand-system");
        systemTitle.setWrapText(true);

        Label brandSubtitle = new Label(
                "Register your sole proprietorship business name with the DTI — "
                        + "from application and payment to your official certificate.");
        brandSubtitle.getStyleClass().add("brand-subtitle");
        brandSubtitle.setWrapText(true);

        VBox features = new VBox(11,
                feature("Register a sole proprietorship business name"),
                feature("Certificate valid for five (5) years, renewable"),
                feature("Affordable fees — from PHP 200.00 + PHP 30.00 stamp tax"),
                feature("Track your application from Pending to Approved"));

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label noteTitle = new Label("Registration guidance");
        noteTitle.getStyleClass().add("brand-note-title");
        Label noteText = new Label(
                "Partnerships and corporations register with the SEC. "
                        + "Cooperatives register with the CDA. Only sole proprietorships register with the DTI.\n"
                        + "Coursework demo · Simulated payments only");
        noteText.getStyleClass().add("brand-note-text");
        noteText.setWrapText(true);
        // Plain VBox (not UiHelper.card) so the translucent brand-note-box style is not overridden.
        VBox noteBox = new VBox(6, noteTitle, noteText);
        noteBox.getStyleClass().add("brand-note-box");
        noteBox.setPadding(new Insets(14));

        brandContent.getChildren().addAll(
                UiHelper.logoPlate(310),
                agency, deptTitle, divider, systemTitle, brandSubtitle,
                features, spacer, noteBox);

        StackPane brandPanel = new StackPane(brandContent);
        brandPanel.getStyleClass().add("brand-panel");
        brandPanel.setPrefWidth(452);
        brandPanel.setMinWidth(400);
        StackPane.setAlignment(brandContent, Pos.CENTER_LEFT);

        // ================= Right form panel =================
        modeCombo.getItems().addAll(MODE_LOCAL, MODE_SERVER);
        // If auto-connect already succeeded, or was attempted and failed, show server mode.
        boolean serverModeStart = app.isRemoteConnected()
                || (NetworkSettings.AUTO_CONNECT && app.getStartupConnectionError() != null);
        modeCombo.setValue(serverModeStart ? MODE_SERVER : MODE_LOCAL);
        modeCombo.getStyleClass().add("text-input");
        modeCombo.setMaxWidth(Double.MAX_VALUE);
        hostField.setText(NetworkSettings.SERVER_IP);
        portField.setText(String.valueOf(NetworkSettings.SERVER_PORT));
        portField.setPrefWidth(95);
        connectionStatus.getStyleClass().add("hint-text");
        connectionStatus.setWrapText(true);

        connectButton.setMaxWidth(Double.MAX_VALUE);
        disconnectButton.setMaxWidth(Double.MAX_VALUE);
        connectButton.setOnAction(e -> handleConnect());
        disconnectButton.setOnAction(e -> {
            app.useLocalServices();
            updateConnectionUi();
        });
        modeCombo.setOnAction(e -> updateConnectionUi());

        HBox hostPortRow = new HBox(10,
                UiHelper.labelledField("Server IP address", hostField),
                UiHelper.labelledField("Port", portField));
        HBox.setHgrow(hostField, Priority.ALWAYS);

        VBox connectionCard = UiHelper.card(
                UiHelper.cardTitle("Connection"),
                UiHelper.labelledField("Mode", modeCombo),
                hostPortRow,
                connectButton,
                disconnectButton,
                connectionStatus);
        connectionCard.setPrefWidth(480);
        connectionCard.setMaxWidth(480);
        updateConnectionUi();

        TextField usernameField = UiHelper.textField("Username");
        PasswordField passwordField = UiHelper.passwordField("Password");
        usernameField.setMaxWidth(Double.MAX_VALUE);
        passwordField.setMaxWidth(Double.MAX_VALUE);

        Button loginButton = UiHelper.primaryButton("Log in");
        loginButton.setMaxWidth(Double.MAX_VALUE);
        loginButton.setDefaultButton(true);

        Runnable doLogin = () -> {
            if (serverModeSelected() && !app.isRemoteConnected()) {
                UiHelper.showError("Not connected",
                        "You chose server mode but are not connected yet. "
                                + "Enter the server IP and port, then click \"Connect to server\" first.");
                return;
            }
            try {
                User user = app.getAuthService().login(usernameField.getText(), passwordField.getText());
                app.getSession().setCurrentUser(user);
                if (user instanceof Applicant applicant) {
                    app.showApplicantDashboard(applicant);
                } else if (user instanceof DTIStaff staff) {
                    app.showStaffApplications(staff);
                }
            } catch (ValidationException | IllegalArgumentException e) {
                UiHelper.showError("Log in failed", e.getMessage());
            }
        };
        loginButton.setOnAction(e -> doLogin.run());
        passwordField.setOnAction(e -> doLogin.run());

        Button registerButton = UiHelper.secondaryButton("Create an applicant account");
        registerButton.setMaxWidth(Double.MAX_VALUE);
        registerButton.setOnAction(e -> {
            if (serverModeSelected() && !app.isRemoteConnected()) {
                UiHelper.showError("Not connected",
                        "Connect to the server first (above), then create your account - "
                                + "it will be stored centrally on the server.");
                return;
            }
            app.showRegister();
        });

        Label sampleStaff = new Label("Sample staff account (demo only):  "
                + AuthService.SAMPLE_STAFF_USERNAME + " / " + AuthService.SAMPLE_STAFF_PASSWORD);
        sampleStaff.getStyleClass().add("demo-note");
        sampleStaff.setWrapText(true);
        sampleStaff.setMaxWidth(Double.MAX_VALUE);

        Label loginHint = new Label("Applicants: create an account, then log in.  DTI admin: use the sample staff account above.");
        loginHint.getStyleClass().add("hint-text");
        loginHint.setWrapText(true);
        loginHint.setAlignment(Pos.CENTER);

        VBox loginCard = UiHelper.card(
                UiHelper.cardTitle("Log in to your account"),
                UiHelper.labelledField("Username", usernameField),
                UiHelper.labelledField("Password", passwordField),
                loginButton,
                registerButton,
                loginHint,
                sampleStaff);
        loginCard.setPrefWidth(480);
        loginCard.setMaxWidth(480);

        Label welcome = new Label("Welcome");
        welcome.getStyleClass().add("page-title");
        welcome.setAlignment(Pos.CENTER);
        Label welcomeSub = new Label("Log in, or connect to the DTI server first if you are on another device.");
        welcomeSub.getStyleClass().add("page-subtitle");
        welcomeSub.setWrapText(true);
        welcomeSub.setAlignment(Pos.CENTER);
        Region welcomeAccent = new Region();
        welcomeAccent.getStyleClass().add("title-accent");
        welcomeAccent.setPrefWidth(76);
        welcomeAccent.setPrefHeight(4);

        Label footer = new Label("Department of Trade and Industry · Business Name Registration System · Coursework demo");
        footer.getStyleClass().add("hint-text");
        footer.setAlignment(Pos.CENTER);

        VBox formContent = new VBox(16, welcome, welcomeAccent, welcomeSub, connectionCard, loginCard, footer);
        formContent.setAlignment(Pos.TOP_CENTER);
        formContent.setPadding(new Insets(34, 28, 28, 28));

        ScrollPane scroll = new ScrollPane(formContent);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().addAll("login-scroll", "login-form-panel");
        HBox.setHgrow(scroll, Priority.ALWAYS);

        getChildren().addAll(brandPanel, scroll);
    }

    /** One check-mark feature row on the brand panel. */
    private HBox feature(String text) {
        Label check = new Label("\u2713");
        check.getStyleClass().add("brand-feature-check");
        check.setAlignment(Pos.CENTER);
        Label label = new Label(text);
        label.getStyleClass().add("brand-feature-text");
        label.setWrapText(true);
        label.setMaxWidth(340);
        HBox row = new HBox(10, check, label);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private boolean serverModeSelected() {
        return MODE_SERVER.equals(modeCombo.getValue());
    }

    private void handleConnect() {
        int port;
        try {
            port = Integer.parseInt(portField.getText() == null ? "" : portField.getText().trim());
        } catch (NumberFormatException e) {
            UiHelper.showError("Invalid port", "Port must be a number (for example 5050).");
            return;
        }
        try {
            app.connectToServer(hostField.getText(), port);
            updateConnectionUi();
            UiHelper.showInfo("Connected",
                    "Connected to the DTI server at " + hostField.getText().trim() + ":" + port + ".\n"
                            + "You can now register or log in - your data lives centrally on the server.");
        } catch (ValidationException e) {
            UiHelper.showError("Connection failed", e.getMessage());
        }
    }

    private void updateConnectionUi() {
        boolean serverMode = serverModeSelected();
        boolean connected = app.isRemoteConnected();
        modeCombo.setDisable(connected);
        hostField.setDisable(!serverMode || connected);
        portField.setDisable(!serverMode || connected);
        connectButton.setDisable(!serverMode || connected);
        disconnectButton.setDisable(!connected);
        if (connected) {
            connectionStatus.getStyleClass().setAll("success-text");
            connectionStatus.setText(app.getConnectionDescription()
                    + " - you can now register or log in.");
        } else if (!serverMode) {
            connectionStatus.getStyleClass().setAll("hint-text");
            connectionStatus.setText("Single-device (local) mode - data stays on this device.");
        } else if (app.getStartupConnectionError() != null) {
            connectionStatus.getStyleClass().setAll("error-text");
            connectionStatus.setText("Could not auto-connect to " + hostField.getText() + ":" + portField.getText()
                    + ". " + app.getStartupConnectionError()
                    + " Start the server on that PC, then click \"Connect to server\" to retry.");
        } else {
            connectionStatus.getStyleClass().setAll("hint-text");
            connectionStatus.setText("Server mode: enter the IP shown in the server window, "
                    + "then click Connect. Both devices must be on the same Wi-Fi/LAN.");
        }
    }
}
