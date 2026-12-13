package com.dti.registration.ui;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.DTIStaff;
import com.dti.registration.model.User;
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
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Login screen (Phase 4, extended for networking).
 *
 * <p>Two modes:</p>
 * <ul>
 *   <li><b>Single-device (local)</b> — the original behaviour: accounts and
 *       applications live in this device's data file.</li>
 *   <li><b>Connect to server</b> — the app talks to a {@code DTIServer} on
 *       another device (same Wi-Fi/LAN): applicants submit from their device,
 *       DTI admin/staff approve from theirs, both against the central database.
 *       Clicking Connect swaps the app's services to the remote
 *       implementations (see {@code MainApp.connectToServer}); every screen
 *       after login works exactly the same in both modes.</li>
 * </ul>
 */
public class LoginView extends VBox {

    private final MainApp app;
    private final ComboBox<String> modeCombo = new ComboBox<>();
    private final TextField hostField = UiHelper.textField("Server IP, e.g. 192.168.1.10");
    private final TextField portField = UiHelper.textField("5050");
    private final Button connectButton = UiHelper.primaryButton("Connect to server");
    private final Button disconnectButton = UiHelper.secondaryButton("Disconnect");
    private final Label connectionStatus = new Label();

    public LoginView(MainApp app) {
        this.app = app;
        getStyleClass().add("auth-screen");
        setAlignment(Pos.CENTER);
        setPadding(new Insets(24));

        Label title = new Label("DTI Business Name Registration System");
        title.getStyleClass().add("auth-title");
        title.setWrapText(true);
        title.setAlignment(Pos.CENTER);

        Label subtitle = new Label("Sole proprietorship registration  ·  Simulated payments");
        subtitle.getStyleClass().add("auth-subtitle");

        // ----- Connection mode panel -----
        modeCombo.getItems().addAll("Single-device (local)", "Connect to server (network)");
        modeCombo.setValue("Single-device (local)");
        modeCombo.getStyleClass().add("text-input");
        modeCombo.setMaxWidth(Double.MAX_VALUE);
        hostField.setText("127.0.0.1");
        portField.setText("5050");
        portField.setPrefWidth(90);
        connectionStatus.getStyleClass().add("hint-text");
        connectionStatus.setWrapText(true);

        connectButton.setMaxWidth(Double.MAX_VALUE);
        disconnectButton.setMaxWidth(Double.MAX_VALUE);
        connectButton.setOnAction(e -> handleConnect(app));
        disconnectButton.setOnAction(e -> {
            app.useLocalServices();
            updateConnectionUi();
        });
        modeCombo.setOnAction(e -> updateConnectionUi());

        HBox hostPortRow = new HBox(8,
                UiHelper.labelledField("Server IP address", hostField),
                UiHelper.labelledField("Port", portField));
        hostPortRow.setFillHeight(true);
        javafx.scene.layout.HBox.setHgrow(hostField, javafx.scene.layout.Priority.ALWAYS);

        VBox connectionCard = UiHelper.card(
                UiHelper.cardTitle("Connection"),
                UiHelper.labelledField("Mode", modeCombo),
                hostPortRow,
                connectButton,
                disconnectButton,
                connectionStatus);
        connectionCard.getStyleClass().add("auth-card");
        connectionCard.setMaxWidth(420);
        updateConnectionUi();

        // ----- Login card -----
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
        sampleStaff.getStyleClass().add("hint-text");
        sampleStaff.setWrapText(true);

        VBox card = UiHelper.card(
                UiHelper.cardTitle("Log in"),
                UiHelper.labelledField("Username", usernameField),
                UiHelper.labelledField("Password", passwordField),
                loginButton,
                registerButton,
                sampleStaff);
        card.getStyleClass().add("auth-card");
        card.setMaxWidth(420);

        getChildren().addAll(title, subtitle, connectionCard, card);
        setSpacing(14);
    }

    private boolean serverModeSelected() {
        return "Connect to server (network)".equals(modeCombo.getValue());
    }

    private void handleConnect(MainApp app) {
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
        } else {
            connectionStatus.getStyleClass().setAll("hint-text");
            connectionStatus.setText("Server mode: enter the IP shown in the server window, "
                    + "then click Connect. Both devices must be on the same Wi-Fi/LAN.");
        }
    }
}
