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
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Full-bleed photo login screen: Makati skyline background with a dark DTI
 * overlay, slim top bar (logo + navigation), and a centered white login card.
 * Connection status/IP controls stay available in a compact row inside the card.
 */
public class LoginView extends StackPane {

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
        getStyleClass().add("auth-root");
        UiHelper.applyCoverBackground(this, "/images/login-bg.jpg");

        // ----- Connection controls (same behaviour as before, compact) -----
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
        connectionStatus.setWrapText(true);
        connectionStatus.setMaxWidth(Double.MAX_VALUE);
        HBox connectionBar = new HBox(10, connectionStatus, connectionToggle);
        connectionBar.setAlignment(Pos.CENTER_LEFT);
        connectionBar.getStyleClass().add("connection-bar");
        HBox.setHgrow(connectionStatus, Priority.ALWAYS);

        // ----- Login card -----
        Label title = new Label("Welcome back");
        title.getStyleClass().add("landing-card-title");
        Label subtitle = new Label("Sign in to manage your business name registration.");
        subtitle.getStyleClass().add("landing-card-subtitle");
        subtitle.setWrapText(true);

        TextField usernameField = UiHelper.textField("Username");
        PasswordField passwordField = UiHelper.passwordField("Password");
        usernameField.setMaxWidth(Double.MAX_VALUE);
        passwordField.setMaxWidth(Double.MAX_VALUE);

        Button loginButton = UiHelper.primaryButton("Log in");
        loginButton.setMaxWidth(Double.MAX_VALUE);
        loginButton.setDefaultButton(true);

        Runnable doLogin = () -> {
            if (serverModeSelected() && !app.isRemoteConnected()) {
                UiHelper.showError("Not connected", "Connect to the server first, or switch to local mode.");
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

        Label newApplicant = new Label("New applicant?");
        newApplicant.getStyleClass().add("hint-text");
        Button createLink = new Button("Create an account");
        createLink.getStyleClass().add("link-button");
        createLink.setOnAction(e -> openRegister());
        HBox registerRow = new HBox(4, newApplicant, createLink);
        registerRow.setAlignment(Pos.CENTER_LEFT);

        Label sampleStaff = new Label("Demo admin:  "
                + AuthService.SAMPLE_STAFF_USERNAME + " / " + AuthService.SAMPLE_STAFF_PASSWORD);
        sampleStaff.getStyleClass().add("demo-note");
        sampleStaff.setMaxWidth(Double.MAX_VALUE);

        VBox card = new VBox(12,
                title,
                subtitle,
                UiHelper.labelledField("Username", usernameField),
                UiHelper.labelledField("Password", passwordField),
                loginButton,
                registerRow,
                connectionBar,
                connectionDetails,
                sampleStaff);
        card.getStyleClass().addAll("card", "landing-card");
        card.setPadding(new Insets(26, 26, 22, 26));
        card.setMaxWidth(440);
        card.setPrefWidth(440);
        card.setMaxHeight(Region.USE_PREF_SIZE);

        StackPane cardWrap = new StackPane(card);
        cardWrap.setPadding(new Insets(6, 20, 18, 20));
        StackPane.setAlignment(card, Pos.CENTER);

        // ----- Overlay + layout -----
        Region overlay = new Region();
        overlay.getStyleClass().add("auth-overlay");

        Label footer = new Label("Coursework demo  ·  Simulated payments only");
        footer.getStyleClass().add("landing-footer");
        HBox footerBox = new HBox(footer);
        footerBox.setAlignment(Pos.CENTER);
        footerBox.setPadding(new Insets(0, 0, 14, 0));

        BorderPane layout = new BorderPane();
        layout.setTop(buildTopBar());
        layout.setCenter(cardWrap);
        layout.setBottom(footerBox);

        setConnectionDetailsVisible(app.getStartupConnectionError() != null && !app.isRemoteConnected());
        updateConnectionUi();

        getChildren().addAll(overlay, layout);
    }

    private HBox buildTopBar() {
        Label brandTitle = new Label("Business Name Registration");
        brandTitle.getStyleClass().add("landing-brand-title");
        HBox brand = new HBox(12, UiHelper.logoPlate(165), brandTitle);
        brand.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button homeButton = new Button("Home");
        homeButton.getStyleClass().add("landing-nav-link");
        homeButton.setOnAction(e -> app.showLogin());

        Button createButton = new Button("Create account");
        createButton.getStyleClass().add("landing-cta");
        createButton.setOnAction(e -> openRegister());

        HBox topBar = new HBox(10, brand, spacer, homeButton, createButton);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(22, 30, 0, 30));
        return topBar;
    }

    private void openRegister() {
        if (serverModeSelected() && !app.isRemoteConnected()) {
            UiHelper.showError("Not connected", "Connect to the server first, or switch to local mode.");
            return;
        }
        app.showRegister();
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
