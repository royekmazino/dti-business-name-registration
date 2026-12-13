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
import javafx.scene.layout.VBox;
import javafx.util.Callback;

import java.time.LocalDate;

/**
 * Applicant registration screen (Phase 4).
 *
 * <p>Collects the login details (username/password — the password is hashed
 * by AuthService, never stored in plain text) PLUS the owner's personal
 * information the DTI form requires: full name, address, date of birth,
 * citizenship, and TIN. The "at least 18" rule is enforced when FILING an
 * application (ApplicationService), not here.</p>
 */
public class RegisterView extends VBox {

    public RegisterView(MainApp app) {
        getStyleClass().add("auth-screen");
        setAlignment(Pos.CENTER);
        setPadding(new Insets(24));

        Label title = new Label("Create your applicant account");
        title.getStyleClass().add("auth-title");

        Label subtitle = new Label("Your personal information below is used for your business name application.");
        subtitle.getStyleClass().add("auth-subtitle");
        subtitle.setWrapText(true);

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

        // Friendlier UX: disable future dates in the picker.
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
            // Cheap checks here (friendly, inline); the real rules live in AuthService.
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
                UiHelper.showInfo("Account created",
                        "Your applicant account has been created. Please log in.");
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
        card.getStyleClass().add("auth-card");
        card.setMaxWidth(500);

        ScrollPane scroll = new ScrollPane(card);
        scroll.setFitToWidth(true);
        scroll.setMaxWidth(520);
        scroll.getStyleClass().add("auth-scroll");

        getChildren().addAll(title, subtitle, scroll);
        setSpacing(12);
    }

    private static boolean isBlank(TextField field) {
        return field.getText() == null || field.getText().isBlank();
    }
}
