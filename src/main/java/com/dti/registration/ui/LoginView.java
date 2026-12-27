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
 * Login screen — a clean DTI portal page: branded left panel with the
 * official logo, and the login card on the right. Connection status stays
 * visible in one compact row; the IP/port controls open only when needed.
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
    private final Button connectionToggle = UiHelper.secondaryButton("Change");
    private final VBox connectionDetails = new VBox(10);
    private final Label connectionStatus = new Label();

    public LoginView(MainApp app) {
        this.app = app;
        getStyleClass().add("login-root");

        // ================= Left brand panel (calm, short copy) =================
        VBox brandContent = new VBox(12);
        brandContent.setPadding(new Insets(40, 36, 32, 36));
        brandContent.setAlignment(Pos.TOP_LEFT);

        Label agency = new Label("REPUBLIC OF THE PHILIPPINES");
        agency.getStyleClass().add("brand-agency");

        Label deptTitle = new Label("Department of Trade\nand Industry");
        deptTitle.getStyleClass().add("brand-title");
        deptTitle.setWrapText(true);

        Region divider = new Region();
        divider.getStyleClass().add("brand-divider");
        divider.setPrefWidth(72);
        divider.setPrefHeight(4);

        Label systemTitle = new Label("Business Name\nRegistration");
        systemTitle.getStyleClass().add("brand-system");
        systemTitle.setWrapText(true);

        Label brandSubtitle = new Label("Register your sole proprietorship with the DTI.");
        brandSubtitle.getStyleClass().add("brand-subtitle");
        brandSubtitle.setWrapText(true);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label demoNote = new Label("Coursework demo · Simulated payments only");
        demoNote.getStyleClass().add("brand-note-text");
        demoNote.setWrapText(true);

        brandContent.getChildren().addAll(
                UiHelper.logoPlate(290), agency, deptTitle, divider, systemTitle, brandSubtitle, spacer, demoNote);

        StackPane brandPanel = new StackPane(brandContent);
        brandPanel.getStyleClass().add("brand-panel");
        brandPanel.setPrefWidth(420);
        brandPanel.setMinWidth(380);
        StackPane.setAlignment(brandContent, Pos.TOP_LEFT);

        // ================= Right form panel =================
        modeCombo.getItems().addAll(MODE_LOCAL, MODE_SERVER);
        boolean serverModeStart = app.isRemoteConnected()
                || (NetworkSettings.AUTO_CONNECT && app.getStartupConnectionError() != null);
        modeCombo.setValue(serverModeStart ? MODE_SERVER : MODE_LOCAL);
        modeCombo.getStyleClass().add("text-input");
        modeCombo.setMaxWidth(Double.MAX_VALUE);

        hostField.setText(NetworkSettings.SERVER_IP);
        portField.setText(String.valueOf(NetworkSettings.SERVER_PORT));
        portField.setPrefWidth(95);

        connectButton.setMaxWidth(Double.MAX_VALUE);
        disconnectButton.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(connectButton, Priority.ALWAYS);
        HBox.setHgrow(disconnectButton, Priority.ALWAYS);
        connectButton.setOnAction(e -> handleConnect());
        disconnectButton.setOnAction(e -> {
            modeCombo.setValue(MODE_LOCAL);
            app.useLocalServices();
            updateConnectionUi();
        });
        modeCombo.setOnAction(e -> updateConnectionUi());

        HBox hostPortRow = new HBox(10,
                UiHelper.labelledField("Server IP address", hostField),
                UiHelper.labelledField("Port", portField));
        HBox.setHgrow(hostField, Priority.ALWAYS);

        connectionDetails.getChildren().addAll(
                UiHelper.labelledField("Mode", modeCombo),
                hostPortRow,
                new HBox(8, connectButton, disconnectButton));
        connectionDetails.setSpacing(10);

        connectionToggle.setOnAction(e -> setConnectionDetailsVisible(!connectionDetails.isVisible()));
        HBox connectionBar = new HBox(10, connectionStatus, connectionToggle);
        connectionBar.setAlignment(Pos.CENTER_LEFT);
        connectionBar.getStyleClass().add("connection-bar");
        HBox.setHgrow(connectionStatus, Priority.ALWAYS);
        connectionStatus.setWrapText(true);

        VBox connectionCard = UiHelper.card(
                UiHelper.cardTitle("Connection"),
                connectionBar,
                connectionDetails);
        connectionCard.setPrefWidth(460);
        connectionCard.setMaxWidth(460);

        // Show the IP/port fields only when the user needs them (or auto-connect failed).
        setConnectionDetailsVisible(app.getStartupConnectionError() != null && !app.isRemoteConnected());
        updateConnectionUi();

        // ================= Login card =================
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
                        "Connect to the server first, or switch to local mode.");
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

        Button registerButton = UiHelper.secondaryButton("Create applicant account");
        registerButton.setMaxWidth(Double.MAX_VALUE);
        registerButton.setOnAction(e -> {
            if (serverModeSelected() && !app.isRemoteConnected()) {
                UiHelper.showError("Not connected",
                        "Connect to the server first, or switch to local mode.");
                return;
            }
            app.showRegister();
        });

        Label sampleStaff = new Label("Demo admin:  "
                + AuthService.SAMPLE_STAFF_USERNAME + " / " + AuthService.SAMPLE_STAFF_PASSWORD);
        sampleStaff.getStyleClass().add("demo-note");
        sampleStaff.setMaxWidth(Double.MAX_VALUE);

        VBox loginCard = UiHelper.card(
                UiHelper.cardTitle("Log in to your account"),
                UiHelper.labelledField("Username", usernameField),
                UiHelper.labelledField("Password", passwordField),
                loginButton,
                registerButton,
                sampleStaff);
        loginCard.setPrefWidth(460);
        loginCard.setMaxWidth(460);

        Label footer = new Label("Department of Trade and Industry  ·  Business Name Registration System");
        footer.getStyleClass().add("hint-text");
        footer.setAlignment(Pos.CENTER);

        VBox formContent = new VBox(16, connectionCard, loginCard, footer);
        formContent.setAlignment(Pos.TOP_CENTER);
        formContent.setPadding(new Insets(48, 28, 28, 28));

        ScrollPane scroll = new ScrollPane(formContent);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().addAll("login-scroll", "login-form-panel");
        HBox.setHgrow(scroll, Priority.ALWAYS);

        getChildren().addAll(brandPanel, scroll);
    }

    private void setConnectionDetailsVisible(boolean visible) {
        connectionDetails.setVisible(visible);
        connectionDetails.setManaged(visible);
        connectionToggle.setText(visible ? "Hide" : "Change");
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
                    "Connected to the DTI server at " + hostField.getText().trim() + ":" + port + ".");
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
            connectionStatus.setText(app.getConnectionDescription());
        } else if (!serverMode) {
            connectionStatus.getStyleClass().setAll("hint-text");
            connectionStatus.setText("Local mode · data stays on this device");
        } else if (app.getStartupConnectionError() != null) {
            connectionStatus.getStyleClass().setAll("error-text");
            connectionStatus.setText("Could not connect to " + hostField.getText() + ":" + portField.getText()
                    + ". Start the server and retry.");
        } else {
            connectionStatus.getStyleClass().setAll("hint-text");
            connectionStatus.setText("Not connected · enter the server IP and port");
        }
    }
}
