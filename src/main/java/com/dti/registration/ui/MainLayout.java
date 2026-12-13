package com.dti.registration.ui;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.DTIStaff;
import com.dti.registration.model.User;
import com.dti.registration.ui.components.UiHelper;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * The app shell used after login: a sidebar for navigation on the left and
 * the current screen's content on the right (scrollable, resizes with the window).
 *
 * <p>The sidebar contents depend on the user's role — applicants and staff
 * get different menus. {@code activeKey} highlights the current menu entry.</p>
 */
public class MainLayout extends BorderPane {

    public static final String KEY_DASHBOARD = "Dashboard";
    public static final String KEY_NEW_APPLICATION = "New Registration";
    public static final String KEY_MY_APPLICATIONS = "My Applications";
    public static final String KEY_MY_CERTIFICATES = "My Certificates";
    public static final String KEY_STAFF_APPLICATIONS = "Applications";

    public MainLayout(MainApp app, User user, String activeKey, Node content) {
        getStyleClass().add("app-root");

        // ----- Sidebar -----
        VBox sidebar = new VBox(8);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPadding(new Insets(18, 14, 18, 14));

        Label appTitle = new Label("DTI Business Name\nRegistration System");
        appTitle.getStyleClass().add("sidebar-title");
        appTitle.setWrapText(true);

        Label userName = new Label(user.getUsername());
        userName.getStyleClass().add("sidebar-user-name");
        Label userRole = new Label(user.getRoleLabel());
        userRole.getStyleClass().add("sidebar-user-role");
        VBox userBox = new VBox(2, userName, userRole);
        userBox.getStyleClass().add("sidebar-user-box");
        userBox.setPadding(new Insets(10));

        sidebar.getChildren().addAll(appTitle, userBox, new Separator());

        if (user instanceof Applicant applicant) {
            sidebar.getChildren().addAll(
                    navButton(app, KEY_DASHBOARD, activeKey, () -> app.showApplicantDashboard(applicant)),
                    navButton(app, KEY_NEW_APPLICATION, activeKey, () -> app.showBusinessTypeSelection(applicant)),
                    navButton(app, KEY_MY_APPLICATIONS, activeKey, () -> app.showApplicationStatus(applicant)),
                    navButton(app, KEY_MY_CERTIFICATES, activeKey, () -> app.showCertificates(applicant)));
        } else if (user instanceof DTIStaff staff) {
            sidebar.getChildren().addAll(
                    navButton(app, KEY_STAFF_APPLICATIONS, activeKey, () -> app.showStaffApplications(staff)));
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        sidebar.getChildren().add(spacer);

        Label demoNote = new Label("Coursework demo\nSimulated payments only");
        demoNote.getStyleClass().add("sidebar-note");
        demoNote.setWrapText(true);

        Button logoutButton = UiHelper.secondaryButton("Log out");
        logoutButton.setMaxWidth(Double.MAX_VALUE);
        logoutButton.setOnAction(e -> {
            if (UiHelper.confirm("Log out", "Are you sure you want to log out?")) {
                app.getAuthService().logout(user);   // remote logout also ends the server session
                app.getSession().clear();
                app.useLocalServices();              // back to single-device defaults for the next login
                app.showLogin();
            }
        });
        sidebar.getChildren().addAll(demoNote, logoutButton);
        setLeft(sidebar);

        // ----- Content (scrolls when the window is small, stretches when large) -----
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("content-scroll");
        setCenter(scroll);
    }

    private Button navButton(MainApp app, String label, String activeKey, Runnable action) {
        Button button = new Button(label);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        button.getStyleClass().add("nav-button");
        if (label.equals(activeKey)) {
            button.getStyleClass().add("nav-button-active");
        }
        button.setOnAction(e -> action.run());
        return button;
    }
}
