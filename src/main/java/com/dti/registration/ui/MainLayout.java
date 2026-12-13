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
import javafx.scene.layout.HBox;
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

        // ----- Sidebar (official logo, user card, menu) -----
        VBox sidebar = new VBox(10);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPadding(new Insets(20, 16, 18, 16));

        Label agency = new Label("DEPARTMENT OF TRADE AND INDUSTRY");
        agency.getStyleClass().add("sidebar-agency");
        agency.setWrapText(true);

        Label appTitle = new Label("Business Name\nRegistration System");
        appTitle.getStyleClass().add("sidebar-title");
        appTitle.setWrapText(true);

        String initials = user.getUsername().length() >= 2
                ? user.getUsername().substring(0, 2).toUpperCase()
                : user.getUsername().toUpperCase();
        Label avatar = new Label(initials);
        avatar.getStyleClass().add("user-avatar");
        avatar.setAlignment(javafx.geometry.Pos.CENTER);

        Label userName = new Label(user.getUsername());
        userName.getStyleClass().add("sidebar-user-name");
        Label userRole = new Label(user.getRoleLabel());
        userRole.getStyleClass().add("sidebar-user-role");
        VBox userTexts = new VBox(2, userName, userRole);
        HBox userBox = new HBox(10, avatar, userTexts);
        userBox.getStyleClass().add("sidebar-user-box");
        userBox.setPadding(new Insets(12));
        userBox.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Label menuLabel = new Label("MENU");
        menuLabel.getStyleClass().add("sidebar-section-label");

        sidebar.getChildren().addAll(
                UiHelper.logoPlate(205), agency, appTitle, userBox, new Separator(), menuLabel);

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

        Label modeNote = new Label(app.getConnectionDescription());
        modeNote.getStyleClass().add("sidebar-note");
        modeNote.setWrapText(true);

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
        sidebar.getChildren().addAll(modeNote, demoNote, logoutButton);
        setLeft(sidebar);

        // ----- Content (scrolls when the window is small, stretches when large) -----
        Region topAccent = new Region();
        topAccent.getStyleClass().add("app-top-accent");
        topAccent.setPrefHeight(6);

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("content-scroll");

        VBox centerBox = new VBox(topAccent, scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        setCenter(centerBox);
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
