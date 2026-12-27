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
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Callback;

import java.time.LocalDate;

/**
 * Applicant registration screen using the same full-bleed photo backdrop,
 * top bar, and centered white card style as the login screen.
 */
public class RegisterView extends StackPane {

    public RegisterView(MainApp app) {
        getStyleClass().add("auth-root");
        UiHelper.applyCoverBackground(this, "/images/login-bg.jpg");

        // ----- Top bar (logo + navigation) -----
        Label brandTitle = new Label("Business Name Registration");
        brandTitle.getStyleClass().add("landing-brand-title");
        HBox brand = new HBox(12, UiHelper.logoPlate(165), brandTitle);
        brand.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button homeButton = new Button("Home");
        homeButton.getStyleClass().add("landing-nav-link");
        homeButton.setOnAction(e -> app.showLogin());

        Button loginButton = new Button("Log in");
        loginButton.getStyleClass().add("landing-cta");
        loginButton.setOnAction(e -> app.showLogin());

        HBox topBar = new HBox(10, brand, spacer, homeButton, loginButton);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(22, 30, 0, 30));

        // ----- Registration form -----
        Label title = new Label("Create applicant account");
        title.getStyleClass().add("landing-card-title");
        Label formSub = new Label("Used for your business name application.");
        formSub.getStyleClass().add("landing-card-subtitle");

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

        for (TextField field : new TextField[]{fullNameField, usernameField, addressField, citizenshipField, tinField}) {
            field.setMaxWidth(Double.MAX_VALUE);
        }
        passwordField.setMaxWidth(Double.MAX_VALUE);
        confirmField.setMaxWidth(Double.MAX_VALUE);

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
                errorLabel.setText("Passwords do not match.");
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
        backButton.setOnAction(e -> app.showLogin());

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(12);
        ColumnConstraints col1 = new ColumnConstraints();
        col1.setPercentWidth(50);
        col1.setHgrow(Priority.ALWAYS);
        ColumnConstraints col2 = new ColumnConstraints();
        col2.setPercentWidth(50);
        col2.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(col1, col2);

        Label accountLabel = new Label("ACCOUNT");
        accountLabel.getStyleClass().add("section-label");
        grid.add(accountLabel, 0, 0, 2, 1);
        grid.add(fieldBox("Full name", fullNameField), 0, 1);
        grid.add(fieldBox("Username", usernameField), 1, 1);
        grid.add(fieldBox("Password", passwordField), 0, 2);
        grid.add(fieldBox("Confirm password", confirmField), 1, 2);

        Label personalLabel = new Label("PERSONAL INFORMATION");
        personalLabel.getStyleClass().add("section-label");
        personalLabel.setPadding(new Insets(6, 0, 0, 0));
        grid.add(personalLabel, 0, 3, 2, 1);
        grid.add(fieldBox("Date of birth", birthDatePicker), 0, 4);
        grid.add(fieldBox("Citizenship", citizenshipField), 1, 4);
        grid.add(fieldBox("TIN", tinField), 0, 5);
        grid.add(fieldBox("Residential address", addressField), 1, 5);

        Label modeNote = new Label(app.isRemoteConnected()
                ? "Server mode · account stored on " + app.getConnectionDescription().replace("Connected to server ", "")
                : "Local mode · account stored on this device");
        modeNote.getStyleClass().add("hint-text");

        HBox buttons = new HBox(10, backButton, registerButton);
        HBox.setHgrow(registerButton, Priority.ALWAYS);

        VBox card = new VBox(12, title, formSub, modeNote, grid, errorLabel, buttons);
        card.getStyleClass().addAll("card", "landing-card");
        card.setPadding(new Insets(24, 28, 24, 28));
        card.setPrefWidth(820);
        card.setMaxWidth(820);

        StackPane cardWrap = new StackPane(card);
        cardWrap.setPadding(new Insets(10, 24, 24, 24));
        StackPane.setAlignment(card, Pos.TOP_CENTER);

        ScrollPane scroll = new ScrollPane(cardWrap);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("landing-scroll");

        Region overlay = new Region();
        overlay.getStyleClass().add("auth-overlay");

        BorderPane layout = new BorderPane();
        layout.setTop(topBar);
        layout.setCenter(scroll);

        getChildren().addAll(overlay, layout);
    }

    private static VBox fieldBox(String label, javafx.scene.Node control) {
        VBox box = UiHelper.labelledField(label, control);
        box.setMaxWidth(Double.MAX_VALUE);
        GridPane.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private static boolean isBlank(TextField field) {
        return field.getText() == null || field.getText().isBlank();
    }
}
