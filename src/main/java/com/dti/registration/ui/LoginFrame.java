package com.dti.registration.ui;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.DTIStaff;
import com.dti.registration.model.User;
import com.dti.registration.network.NetworkSettings;
import com.dti.registration.service.AuthService;
import com.dti.registration.service.ValidationException;
import com.dti.registration.ui.components.UiHelper;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Dimension;

/**
 * NetBeans JFrame Form for the login screen. The visual layout lives in
 * LoginFrame.form; this class wires the existing login, register, and
 * connection behaviour to the form components.
 */
public class LoginFrame extends javax.swing.JFrame {

    private static final String MODE_LOCAL = "Single-device (local)";
    private static final String MODE_SERVER = "Connect to server (network)";

    private final MainApp app;

    /** Creates new form LoginFrame (used by the form editor). */
    public LoginFrame() {
        this(null);
    }

    public LoginFrame(MainApp app) {
        this.app = app;
        initComponents();
        finishSetup();
        if (app != null) {
            getContentPane().setPreferredSize(new Dimension(1280, 800));
            pack();
        }
    }

    /** Replaces the login content with the registration panel. */
    public void showRegisterView(JPanel registerPanel) {
        getRootPane().setDefaultButton(null);
        setContentPane(registerPanel);
        revalidate();
        repaint();
    }

    private void finishSetup() {
        getContentPane().setBackground(UiHelper.BG);
        signInPanel.setBorder(UiHelper.titledBorder("Sign In"));
        connectionPanel.setBorder(UiHelper.titledBorder("Connection"));

        JLabel logo = UiHelper.logoLabel(138);
        if (logo.getIcon() != null) {
            brandLogoLabel.setIcon(logo.getIcon());
            brandLogoLabel.setText("");
        }

        usernameField.setToolTipText("Enter your username");
        passwordField.setToolTipText("Enter your password");
        modeCombo.setModel(new DefaultComboBoxModel<>(new String[]{MODE_LOCAL, MODE_SERVER}));
        hostField.setText(NetworkSettings.SERVER_IP);
        portField.setText(String.valueOf(NetworkSettings.SERVER_PORT));

        if (app == null) {
            modeCombo.setSelectedIndex(0);
            hostField.setEnabled(false);
            portField.setEnabled(false);
            connectButton.setEnabled(false);
            disconnectButton.setEnabled(false);
            connectionStatusLabel.setText("Local mode \u00b7 data stays on this device");
            return;
        }

        boolean serverModeStart = app.isRemoteConnected()
                || (NetworkSettings.AUTO_CONNECT && app.getStartupConnectionError() != null);
        modeCombo.setSelectedItem(serverModeStart ? MODE_SERVER : MODE_LOCAL);
        modeCombo.addActionListener(e -> updateConnectionUi());
        connectButton.addActionListener(e -> handleConnect());
        disconnectButton.addActionListener(e -> {
            modeCombo.setSelectedItem(MODE_LOCAL);
            app.useLocalServices();
            updateConnectionUi();
        });
        loginButton.addActionListener(e -> doLogin());
        passwordField.addActionListener(e -> doLogin());
        createAccountButton.addActionListener(e -> openRegister());
        getRootPane().setDefaultButton(loginButton);
        updateConnectionUi();
    }

    private boolean serverModeSelected() {
        return MODE_SERVER.equals(modeCombo.getSelectedItem());
    }

    private void doLogin() {
        if (serverModeSelected() && !app.isRemoteConnected()) {
            UiHelper.showError("Not connected", "Connect to the server first, or switch to local mode.");
            return;
        }
        try {
            User user = app.getAuthService().login(usernameField.getText(),
                    new String(passwordField.getPassword()));
            app.getSession().setCurrentUser(user);
            if (user instanceof Applicant applicant) {
                app.showApplicantDashboard(applicant);
            } else if (user instanceof DTIStaff staff) {
                app.showStaffApplications(staff);
            }
        } catch (ValidationException | IllegalArgumentException e) {
            UiHelper.showError("Log in failed", e.getMessage());
        }
    }

    private void openRegister() {
        if (serverModeSelected() && !app.isRemoteConnected()) {
            UiHelper.showError("Not connected", "Connect to the server first, or switch to local mode.");
            return;
        }
        app.showRegister();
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
            UiHelper.showInfo("Connected", "Connected to the DTI server at "
                    + hostField.getText().trim() + ":" + port + ".");
        } catch (ValidationException e) {
            UiHelper.showError("Connection failed", e.getMessage());
        }
    }

    private void updateConnectionUi() {
        boolean serverMode = serverModeSelected();
        boolean connected = app.isRemoteConnected();
        modeCombo.setEnabled(!connected);
        hostField.setEnabled(serverMode && !connected);
        portField.setEnabled(serverMode && !connected);
        connectButton.setEnabled(serverMode && !connected);
        disconnectButton.setEnabled(connected);

        if (connected) {
            connectionStatusLabel.setForeground(UiHelper.SUCCESS);
            connectionStatusLabel.setText(app.getConnectionDescription());
        } else if (!serverMode) {
            connectionStatusLabel.setForeground(UiHelper.MUTED);
            connectionStatusLabel.setText("Local mode \u00b7 data stays on this device");
        } else if (app.getStartupConnectionError() != null) {
            connectionStatusLabel.setForeground(UiHelper.ERROR);
            connectionStatusLabel.setText("Could not connect to " + hostField.getText() + ":"
                    + portField.getText() + ". Start the server and retry.");
        } else {
            connectionStatusLabel.setForeground(UiHelper.MUTED);
            connectionStatusLabel.setText("Not connected \u00b7 enter the server IP and port");
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        brandLogoLabel = new javax.swing.JLabel();
        brandTitleLabel = new javax.swing.JLabel();
        brandSubLabel = new javax.swing.JLabel();
        signInPanel = new javax.swing.JPanel();
        usernameLabel = new javax.swing.JLabel();
        usernameField = new javax.swing.JTextField();
        passwordLabel = new javax.swing.JLabel();
        passwordField = new javax.swing.JPasswordField();
        loginButton = new javax.swing.JButton();
        createAccountButton = new javax.swing.JButton();
        connectionPanel = new javax.swing.JPanel();
        modeLabel = new javax.swing.JLabel();
        modeCombo = new javax.swing.JComboBox();
        hostLabel = new javax.swing.JLabel();
        hostField = new javax.swing.JTextField();
        portLabel = new javax.swing.JLabel();
        portField = new javax.swing.JTextField();
        connectionStatusLabel = new javax.swing.JLabel();
        connectButton = new javax.swing.JButton();
        disconnectButton = new javax.swing.JButton();
        demoLabel = new javax.swing.JLabel();
        footerLabel = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("DTI Business Name Registration System");
        setResizable(false);
        getContentPane().setLayout(null);

        brandLogoLabel.setFont(new java.awt.Font("Tahoma", 1, 24)); // NOI18N
        brandLogoLabel.setForeground(new java.awt.Color(8, 58, 107));
        brandLogoLabel.setText("DTI");
        getContentPane().add(brandLogoLabel);
        brandLogoLabel.setBounds(24, 12, 140, 36);

        brandTitleLabel.setFont(new java.awt.Font("Tahoma", 1, 15)); // NOI18N
        brandTitleLabel.setForeground(new java.awt.Color(17, 17, 17));
        brandTitleLabel.setText("BUSINESS NAME REGISTRATION SYSTEM");
        getContentPane().add(brandTitleLabel);
        brandTitleLabel.setBounds(178, 15, 520, 24);

        brandSubLabel.setFont(new java.awt.Font("Tahoma", 0, 11)); // NOI18N
        brandSubLabel.setForeground(new java.awt.Color(85, 85, 85));
        brandSubLabel.setText("Department of Trade and Industry");
        getContentPane().add(brandSubLabel);
        brandSubLabel.setBounds(178, 39, 400, 18);

        signInPanel.setLayout(null);

        usernameLabel.setText("Username:");
        signInPanel.add(usernameLabel);
        usernameLabel.setBounds(28, 32, 78, 20);
        signInPanel.add(usernameField);
        usernameField.setBounds(112, 28, 416, 28);

        passwordLabel.setText("Password:");
        signInPanel.add(passwordLabel);
        passwordLabel.setBounds(28, 68, 78, 20);
        signInPanel.add(passwordField);
        passwordField.setBounds(112, 64, 416, 28);

        loginButton.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        loginButton.setText("LOG IN");
        signInPanel.add(loginButton);
        loginButton.setBounds(264, 104, 112, 30);

        createAccountButton.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        createAccountButton.setText("CREATE ACCOUNT");
        signInPanel.add(createAccountButton);
        createAccountButton.setBounds(384, 104, 156, 30);

        getContentPane().add(signInPanel);
        signInPanel.setBounds(360, 180, 560, 150);

        connectionPanel.setLayout(null);

        modeLabel.setText("Mode:");
        connectionPanel.add(modeLabel);
        modeLabel.setBounds(28, 30, 78, 20);
        connectionPanel.add(modeCombo);
        modeCombo.setBounds(112, 26, 416, 28);

        hostLabel.setText("Server IP:");
        connectionPanel.add(hostLabel);
        hostLabel.setBounds(28, 66, 78, 20);
        connectionPanel.add(hostField);
        hostField.setBounds(112, 62, 416, 28);

        portLabel.setText("Port:");
        connectionPanel.add(portLabel);
        portLabel.setBounds(28, 102, 78, 20);
        connectionPanel.add(portField);
        portField.setBounds(112, 98, 92, 28);

        connectionStatusLabel.setFont(new java.awt.Font("Tahoma", 0, 11)); // NOI18N
        connectionStatusLabel.setForeground(new java.awt.Color(85, 85, 85));
        connectionStatusLabel.setText("Local mode · data stays on this device");
        connectionPanel.add(connectionStatusLabel);
        connectionStatusLabel.setBounds(30, 132, 500, 18);

        connectButton.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        connectButton.setText("CONNECT TO SERVER");
        connectionPanel.add(connectButton);
        connectButton.setBounds(226, 156, 180, 28);

        disconnectButton.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        disconnectButton.setText("DISCONNECT");
        connectionPanel.add(disconnectButton);
        disconnectButton.setBounds(414, 156, 122, 28);

        getContentPane().add(connectionPanel);
        connectionPanel.setBounds(360, 344, 560, 200);

        demoLabel.setFont(new java.awt.Font("Tahoma", 0, 11)); // NOI18N
        demoLabel.setForeground(new java.awt.Color(85, 85, 85));
        demoLabel.setText("Demo admin:  dti_staff / Staff123!");
        getContentPane().add(demoLabel);
        demoLabel.setBounds(360, 556, 560, 20);

        footerLabel.setFont(new java.awt.Font("Tahoma", 0, 11)); // NOI18N
        footerLabel.setForeground(new java.awt.Color(102, 102, 102));
        footerLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        footerLabel.setText("Coursework demo · Simulated payments only");
        getContentPane().add(footerLabel);
        footerLabel.setBounds(0, 760, 1280, 20);

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel brandLogoLabel;
    private javax.swing.JLabel brandSubLabel;
    private javax.swing.JLabel brandTitleLabel;
    private javax.swing.JButton connectButton;
    private javax.swing.JPanel connectionPanel;
    private javax.swing.JLabel connectionStatusLabel;
    private javax.swing.JButton createAccountButton;
    private javax.swing.JLabel demoLabel;
    private javax.swing.JButton disconnectButton;
    private javax.swing.JLabel footerLabel;
    private javax.swing.JTextField hostField;
    private javax.swing.JLabel hostLabel;
    private javax.swing.JButton loginButton;
    private javax.swing.JComboBox modeCombo;
    private javax.swing.JLabel modeLabel;
    private javax.swing.JPasswordField passwordField;
    private javax.swing.JLabel passwordLabel;
    private javax.swing.JTextField portField;
    private javax.swing.JLabel portLabel;
    private javax.swing.JPanel signInPanel;
    private javax.swing.JTextField usernameField;
    private javax.swing.JLabel usernameLabel;
    // End of variables declaration//GEN-END:variables
}
