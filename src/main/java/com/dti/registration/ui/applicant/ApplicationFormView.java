package com.dti.registration.ui.applicant;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.Business;
import com.dti.registration.service.ValidationException;
import com.dti.registration.ui.MainApp;
import com.dti.registration.ui.components.StepIndicator;
import com.dti.registration.ui.components.UiHelper;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Step 2 of the registration wizard (Phase 5): propose up to 3 business names
 * and confirm the owner and business details, then submit.
 *
 * <p>Owner information comes from the applicant account created at
 * registration (shown read-only so the user can verify it). Name
 * availability is checked live against the system; the authoritative
 * duplicate/age/agency checks run again in ApplicationService on submit.</p>
 */
public class ApplicationFormView extends VBox {

    public ApplicationFormView(MainApp app, Applicant applicant, Business business) {
        setSpacing(16);
        setPadding(new Insets(24));

        TextField name1 = UiHelper.textField("First proposed business name (required)");
        TextField name2 = UiHelper.textField("Second proposed business name (optional)");
        TextField name3 = UiHelper.textField("Third proposed business name (optional)");

        Label liveHint = new Label();
        liveHint.getStyleClass().add("hint-text");
        liveHint.setWrapText(true);

        // Live availability feedback as the applicant types.
        for (TextField field : List.of(name1, name2, name3)) {
            field.textProperty().addListener((obs, old, value) -> {
                String text = field.getText() == null ? "" : field.getText().trim();
                if (text.isEmpty()) {
                    liveHint.setText("");
                } else if (app.getApplicationService().isNameAlreadyRegistered(text, null)) {
                    liveHint.setText("'" + text + "' appears to be already registered or pending. "
                            + "Please choose a different name.");
                } else {
                    liveHint.setText("'" + text + "' looks available so far (final check happens on submit).");
                }
            });
        }

        Button submitButton = UiHelper.primaryButton("Submit application");
        submitButton.setOnAction(e -> handleSubmit(app, applicant, business, List.of(name1, name2, name3)));

        Button backButton = UiHelper.secondaryButton("Back to business type");
        backButton.setOnAction(e -> app.showBusinessTypeSelection(applicant));

        GridPane ownerGrid = new GridPane();
        ownerGrid.setHgap(24);
        ownerGrid.setVgap(8);
        ownerGrid.add(UiHelper.readonlyField("Owner (from your account)", applicant.getFullName()), 0, 0);
        ownerGrid.add(UiHelper.readonlyField("Date of birth / age",
                applicant.getBirthDate() + " - age " + applicant.getAgeOn(LocalDate.now())
                        + (applicant.isAtLeast18On(LocalDate.now()) ? "" : " (must be 18 or older to file)")), 1, 0);
        ownerGrid.add(UiHelper.readonlyField("Citizenship", applicant.getCitizenship()), 0, 1);
        ownerGrid.add(UiHelper.readonlyField("TIN", applicant.getTin()), 1, 1);
        ownerGrid.add(UiHelper.readonlyField("Residential address", applicant.getResidentialAddress()), 0, 2);

        GridPane businessGrid = new GridPane();
        businessGrid.setHgap(24);
        businessGrid.setVgap(8);
        businessGrid.add(UiHelper.readonlyField("Business type", business.getBusinessTypeLabel()), 0, 0);
        businessGrid.add(UiHelper.readonlyField("Territorial scope",
                business.getTerritorialScope().getDisplayName()
                        + " - fee " + UiHelper.money(business.getTerritorialScope().getFee())), 1, 0);
        businessGrid.add(UiHelper.readonlyField("Business address", business.getBusinessAddress()), 0, 1);
        businessGrid.add(UiHelper.readonlyField("Business activity", business.getBusinessActivity()), 1, 1);

        getChildren().addAll(
                UiHelper.pageHeader("Propose your business names",
                        "You may propose up to three names. DTI staff will approve one of them if it is available."),
                StepIndicator.forRegistration(1),
                UiHelper.card(UiHelper.cardTitle("Business owner"), ownerGrid),
                UiHelper.card(UiHelper.cardTitle("Business"), businessGrid),
                UiHelper.card(
                        UiHelper.cardTitle("Proposed business names (up to 3)"),
                        UiHelper.labelledField("1st choice", name1),
                        UiHelper.labelledField("2nd choice", name2),
                        UiHelper.labelledField("3rd choice", name3),
                        liveHint,
                        new HBox(10, submitButton, backButton)));
    }

    private void handleSubmit(MainApp app, Applicant applicant, Business business, List<TextField> nameFields) {
        List<String> names = new ArrayList<>();
        for (TextField field : nameFields) {
            if (field.getText() != null && !field.getText().isBlank()) {
                names.add(field.getText().trim());
            }
        }
        if (names.isEmpty()) {
            UiHelper.showError("Business name required",
                    "Please enter at least one proposed business name.");
            return;
        }
        String summary = "Submit this application?\n\n"
                + "Names: " + String.join(", ", names) + "\n"
                + "Scope: " + business.getTerritorialScope().getDisplayName()
                + " (" + UiHelper.money(business.getTerritorialScope().getFee()) + " + PHP 30.00 stamp tax)\n\n"
                + "You will pay next, then DTI staff will review it.";
        if (!UiHelper.confirm("Confirm submission", summary)) {
            return;
        }
        try {
            Application application = app.getApplicationService().submitApplication(applicant, business, names);
            UiHelper.showInfo("Application submitted",
                    "Application " + application.getApplicationId() + " has been submitted.\n"
                            + "Please pay the registration fee next.");
            app.showPayment(applicant, application);
        } catch (ValidationException | IllegalArgumentException ex) {
            UiHelper.showError("Cannot submit application", ex.getMessage());
        }
    }
}
