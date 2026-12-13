package com.dti.registration.ui;

import com.dti.registration.service.ValidationException;
import com.dti.registration.ui.components.UiHelper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Callback;

import java.time.LocalDate;

/**
 * Applicant registration screen — now with the same DTI brand panel as the
 * redesigned login screen, so the auth flow looks like one portal.
 *
 * <p>Collects login details (password is hashed by AuthService, never stored
 * in plain text) plus the owner's personal information: full name, address,
 * date of birth, citizenship, TIN. The "at least 18" rule is enforced when
 * FILING an application, not here.</p>
 */
public class RegisterView extends HBox {

    public RegisterView(MainApp app) {
        getStyleClass().add("login-root");

        // ----- Slim brand panel (matches login) -----
        Label agency = new Label("REPUBLIC OF THE PHILIPPINES");
        agency.getStyleClass().add("brand-agency");
        Label deptTitle = new Label("Department of Trade\nand Industry");
        deptTitle.getStyleClass().add("brand-title");
        deptTitle.setWrapText(true);
        Region divider = new Region();
        divider.getStyleClass().add("brand-divider");
        divider.setPrefWidth(72);
        divider.setPrefHeight(4);
        Label systemTitle = new Label("Business Name\nRegistration System");
        systemTitle.getStyleClass().add("brand-system");
        systemTitle.setWrapText(true);
        Label subtitle = new Label("Create your applicant account to register a sole proprietorship business name with the DTI.");
        subtitle.getStyleClass().add("brand-subtitle");
        subtitle.setWrapText(true);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label noteTitle = new Label("Your information is safe");
        noteTitle.getStyleClass().add("brand-note-title");
        Label noteText = new Label("Passwords are stored only as salted hashes. "
                + "Your personal information is used for your business name application.");
        noteText.getStyleClass().add("brand-note-text");
        noteText.setWrapText(true);
        // Plain VBox (not UiHelper.card) so the translucent brand-note-box style is not overridden.
        VBox noteBox = new VBox(6, noteTitle, noteText);
        noteBox.getStyleClass().add("brand-note-box");
        noteBox.setPadding(new Insets(14));

        VBox brandContent = new VBox(13, UiHelper.logoPlate(250), agency, deptTitle, divider,
                systemTitle, subtitle, spacer, noteBox);
        brandContent.setPadding(new Insets(34, 30, 28, 30));
        StackPane brandPanel = new StackPane(brandContent);
        brandPanel.getStyleClass().add("brand-panel");
        brandPanel.setPrefWidth(350);
        brandPanel.setMinWidth(320);
        StackPane.setAlignment(brandContent, Pos.CENTER_LEFT);

        // ----- Registration form -----
        Label title = new Label("Create your applicant account");
        title.getStyleClass().add("page-title");
        Label formSub = new Label("Your personal information below is used for your business name application.");
        formSub.getStyleClass().add("page-subtitle");
        formSub.setWrapText(true);
        Region accent = new Region();
        accent.getStyleClass().add("title-accent");
        accent.setPrefWidth(72);
        accent.setPrefHeight(4);

        TextField fullNameField = UiHelper.textField("e.g. Maria Clara Dela Cruz");
        TextField usernameField = UiHelper.textField("Choose a username");
        PasswordField passwordField = UiHelper.passwordField("At least 8 characters, with a letter and a number");
        PasswordField confirmField = UiHelper.passwordField("Repeat your password");
        TextField addressField = UiHelper.textField("House no., street, barangay, city/municipality, province");
        DatePicker birthDatePicker = new DatePicker();
        birthDatePicker.setPromptText("Date of birth");
        birthDatePicker.getStyleClass().add("text-input");
        birthDatePicker.setMaxWidth(Double.MAX_VALUE);
        TextField citizenshipField = UiHelper.textField("e.g. Filipino");
        TextField tinField = UiHelper.textField("Tax Identification Number");

        Callback<DatePicker, DateCell> dayCellFactory = picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setDisable(item.isAfter(LocalDate.now()));
            }
        };
        birthDatePicker.setDayCellFactory(dayCellFactory);

        Label errorLabel = new Label();
        errorLabel.getStyleClass().add("error-text");
        errorLabel.setWrapText(true);

        Button registerButton = UiHelper.primaryButton("Register");
        registerButton.setMaxWidth(Double.MAX_VALUE);
        registerButton.setOnAction(e -> {
            if (isBlank(fullNameField) || isBlank(usernameField) || isBlank(addressField)
                    || isBlank(citizenshipField) || isBlank(tinField)
                    || passwordField.getText() == null || passwordField.getText().isEmpty()
                    || birthDatePicker.getValue() == null) {
                errorLabel.setText("Please fill in all fields, including your date of birth.");
                return;
            }
            if (!passwordField.getText().equals(confirmField.getText())) {
                errorLabel.setText("Passwords do not match. Please type the same password twice.");
                return;
            }
            try {
                app.getAuthService().registerApplicant(
                        usernameField.getText(), passwordField.getText(),
                        fullNameField.getText(), addressField.getText(),
                        birthDatePicker.getValue(), citizenshipField.getText(), tinField.getText());
                UiHelper.showInfo("Account created", "Your applicant account has been created. Please log in.");
                app.showLogin();
            } catch (ValidationException | IllegalArgumentException ex) {
                errorLabel.setText(ex.getMessage());
            }
        });

        Button backButton = UiHelper.secondaryButton("Back to log in");
        backButton.setMaxWidth(Double.MAX_VALUE);
        backButton.setOnAction(e -> app.showLogin());

        Label modeNote = new Label(app.isRemoteConnected()
                ? "Network mode: this account will be created on the server (" + app.getConnectionDescription() + ")."
                : "Local mode: this account will be stored on this device.");
        modeNote.getStyleClass().add("hint-text");
        modeNote.setWrapText(true);

        VBox card = UiHelper.card(
                UiHelper.cardTitle("Applicant registration"),
                modeNote,
                UiHelper.labelledField("Full name", fullNameField),
                UiHelper.labelledField("Username", usernameField),
                UiHelper.labelledField("Password", passwordField),
                UiHelper.labelledField("Confirm password", confirmField),
                UiHelper.labelledField("Residential address", addressField),
                UiHelper.labelledField("Date of birth", birthDatePicker),
                UiHelper.labelledField("Citizenship", citizenshipField),
                UiHelper.labelledField("TIN", tinField),
                errorLabel,
                registerButton,
                backButton);
        card.setPrefWidth(560);
        card.setMaxWidth(560);

        VBox formContent = new VBox(14, title, accent, formSub, card);
        formContent.setAlignment(Pos.TOP_CENTER);
        formContent.setPadding(new Insets(32, 28, 28, 28));

        ScrollPane scroll = new ScrollPane(formContent);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().addAll("login-scroll", "login-form-panel");
        HBox.setHgrow(scroll, Priority.ALWAYS);

        getChildren().addAll(brandPanel, scroll);
    }

    private static boolean isBlank(TextField field) {
        return field.getText() == null || field.getText().isBlank();
    }
}
