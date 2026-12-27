package com.dti.registration.ui;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.DTIStaff;
import com.dti.registration.model.User;
import com.dti.registration.ui.components.UiHelper;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.UIManager;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.util.Locale;

/**
 * NetBeans JFrame Form for the main application window: top user bar, left
 * navigation buttons, and the content area where the dynamic JPanel screens
 * are placed. The visual layout lives in MainFrame.form.
 */
public class MainFrame extends javax.swing.JFrame {

    public static final String KEY_DASHBOARD = "Dashboard";
    public static final String KEY_NEW_APPLICATION = "New Registration";
    public static final String KEY_MY_APPLICATIONS = "My Applications";
    public static final String KEY_MY_CERTIFICATES = "My Certificates";
    public static final String KEY_STAFF_APPLICATIONS = "Applications";

    private static final Color ACTIVE_BUTTON_BG = new Color(0xB3CCE7);
    private static final Color ACTIVE_BUTTON_BORDER = new Color(0x567BA3);

    private final MainApp app;
    private final User user;

    /** Creates new form MainFrame (used by the form editor). */
    public MainFrame() {
        this.app = null;
        this.user = null;
        initComponents();
    }

    public MainFrame(MainApp app, User user, String activeKey, JComponent content) {
        this.app = app;
        this.user = user;
        initComponents();
        finishSetup(activeKey, content);
        getContentPane().setPreferredSize(new Dimension(1280, 800));
        pack();
    }

    /** Replaces the content area and highlights the matching navigation button. */
    public void showContent(String activeKey, JComponent content) {
        contentHost.removeAll();
        contentHost.add(content, BorderLayout.CENTER);
        contentHost.revalidate();
        contentHost.repaint();
        updateActive(activeKey);
    }

    private void finishSetup(String activeKey, JComponent content) {
        getContentPane().setBackground(UiHelper.BG);
        topBarPanel.setBackground(new Color(0xF7F7F7));
        topBarPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xBDBDBD)),
                BorderFactory.createEmptyBorder(0, 0, 0, 0)));
        sidebarPanel.setBackground(UiHelper.BG);
        sidebarPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(0xB5B5B5)));
        contentHost.setBackground(UiHelper.BG);

        userIconLabel.setIcon(UiHelper.userIconIcon(22));
        userIconLabel.setText("");
        userLabel.setText("User: " + user.getUsername()
                + " (" + user.getRoleLabel().toUpperCase(Locale.ROOT) + ")");
        modeNoteLabel.setText("<html><body style='width:130px'>"
                + UiHelper.escapeHtml(app.getConnectionDescription()) + "</body></html>");

        configureRoleButtons();
        wireNavigation();
        signOutButton.addActionListener(e -> {
            if (UiHelper.confirm("Log out", "Are you sure you want to log out?")) {
                app.getAuthService().logout(user);
                app.getSession().clear();
                app.useLocalServices();
                app.showLogin();
            }
        });

        updateActive(activeKey);
        showContent(activeKey, content);
    }

    private void configureRoleButtons() {
        boolean applicant = user instanceof Applicant;
        dashboardButton.setVisible(applicant);
        newRegistrationButton.setVisible(applicant);
        myApplicationsButton.setVisible(applicant);
        myCertificatesButton.setVisible(applicant);
        applicationsButton.setVisible(!applicant);
    }

    private void wireNavigation() {
        if (user instanceof Applicant applicant) {
            dashboardButton.addActionListener(e -> app.showApplicantDashboard(applicant));
            newRegistrationButton.addActionListener(e -> app.showBusinessTypeSelection(applicant));
            myApplicationsButton.addActionListener(e -> app.showApplicationStatus(applicant));
            myCertificatesButton.addActionListener(e -> app.showCertificates(applicant));
        } else if (user instanceof DTIStaff staff) {
            applicationsButton.addActionListener(e -> app.showStaffApplications(staff));
        }
    }

    private void updateActive(String activeKey) {
        setActive(dashboardButton, KEY_DASHBOARD.equals(activeKey));
        setActive(newRegistrationButton, KEY_NEW_APPLICATION.equals(activeKey));
        setActive(myApplicationsButton, KEY_MY_APPLICATIONS.equals(activeKey));
        setActive(myCertificatesButton, KEY_MY_CERTIFICATES.equals(activeKey));
        setActive(applicationsButton, KEY_STAFF_APPLICATIONS.equals(activeKey));
    }

    private static void setActive(JButton button, boolean active) {
        if (active) {
            button.setBackground(ACTIVE_BUTTON_BG);
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(ACTIVE_BUTTON_BORDER),
                    BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        } else {
            button.setBackground(UIManager.getColor("Button.background"));
            button.setBorder(UIManager.getBorder("Button.border"));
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

        topBarPanel = new javax.swing.JPanel();
        userIconLabel = new javax.swing.JLabel();
        userLabel = new javax.swing.JLabel();
        signOutButton = new javax.swing.JButton();
        sidebarPanel = new javax.swing.JPanel();
        dashboardButton = new javax.swing.JButton();
        newRegistrationButton = new javax.swing.JButton();
        myApplicationsButton = new javax.swing.JButton();
        myCertificatesButton = new javax.swing.JButton();
        applicationsButton = new javax.swing.JButton();
        modeNoteLabel = new javax.swing.JLabel();
        contentHost = new javax.swing.JPanel();
        contentPlaceholderLabel = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("DTI Business Name Registration System");
        setResizable(false);

        topBarPanel.setBackground(new java.awt.Color(247, 247, 247));
        topBarPanel.setLayout(null);

        userIconLabel.setFont(new java.awt.Font("Tahoma", 1, 16)); // NOI18N
        userIconLabel.setForeground(new java.awt.Color(34, 34, 34));
        userIconLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        userIconLabel.setText("\u25cf");
        topBarPanel.add(userIconLabel);
        userIconLabel.setBounds(12, 8, 24, 24);

        userLabel.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        userLabel.setForeground(new java.awt.Color(17, 17, 17));
        userLabel.setText("User: Royeks (APPLICANT)");
        topBarPanel.add(userLabel);
        userLabel.setBounds(42, 10, 460, 22);

        signOutButton.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        signOutButton.setText("Sign out");
        topBarPanel.add(signOutButton);
        signOutButton.setBounds(1152, 6, 116, 30);

        sidebarPanel.setBackground(new java.awt.Color(238, 238, 238));
        sidebarPanel.setLayout(null);

        dashboardButton.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        dashboardButton.setText("Dashboard");
        sidebarPanel.add(dashboardButton);
        dashboardButton.setBounds(10, 12, 150, 42);

        newRegistrationButton.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        newRegistrationButton.setText("New Registration");
        sidebarPanel.add(newRegistrationButton);
        newRegistrationButton.setBounds(10, 64, 150, 42);

        myApplicationsButton.setBackground(new java.awt.Color(179, 204, 231));
        myApplicationsButton.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        myApplicationsButton.setText("My Applications");
        sidebarPanel.add(myApplicationsButton);
        myApplicationsButton.setBounds(10, 116, 150, 42);

        myCertificatesButton.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        myCertificatesButton.setText("My Certificates");
        sidebarPanel.add(myCertificatesButton);
        myCertificatesButton.setBounds(10, 168, 150, 42);

        applicationsButton.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        applicationsButton.setText("Applications");
        applicationsButton.setVisible(false);
        sidebarPanel.add(applicationsButton);
        applicationsButton.setBounds(10, 12, 150, 42);

        modeNoteLabel.setFont(new java.awt.Font("Tahoma", 0, 11)); // NOI18N
        modeNoteLabel.setForeground(new java.awt.Color(85, 85, 85));
        modeNoteLabel.setText("Single-device (local) mode");
        sidebarPanel.add(modeNoteLabel);
        modeNoteLabel.setBounds(10, 704, 150, 38);

        contentHost.setBackground(new java.awt.Color(238, 238, 238));
        contentHost.setLayout(new java.awt.BorderLayout());

        contentPlaceholderLabel.setFont(new java.awt.Font("Tahoma", 0, 12)); // NOI18N
        contentPlaceholderLabel.setForeground(new java.awt.Color(136, 136, 136));
        contentPlaceholderLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        contentPlaceholderLabel.setText("Screen content area");
        contentHost.add(contentPlaceholderLabel, java.awt.BorderLayout.CENTER);

        getContentPane().setLayout(null);

        getContentPane().add(topBarPanel);
        topBarPanel.setBounds(0, 0, 1280, 42);

        getContentPane().add(sidebarPanel);
        sidebarPanel.setBounds(0, 42, 170, 758);

        getContentPane().add(contentHost);
        contentHost.setBounds(170, 42, 1110, 758);
    }// </editor-fold>//GEN-END:initComponents

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton applicationsButton;
    private javax.swing.JPanel contentHost;
    private javax.swing.JLabel contentPlaceholderLabel;
    private javax.swing.JButton dashboardButton;
    private javax.swing.JLabel modeNoteLabel;
    private javax.swing.JButton myApplicationsButton;
    private javax.swing.JButton myCertificatesButton;
    private javax.swing.JButton newRegistrationButton;
    private javax.swing.JPanel sidebarPanel;
    private javax.swing.JButton signOutButton;
    private javax.swing.JPanel topBarPanel;
    private javax.swing.JLabel userIconLabel;
    private javax.swing.JLabel userLabel;
    // End of variables declaration//GEN-END:variables
}
