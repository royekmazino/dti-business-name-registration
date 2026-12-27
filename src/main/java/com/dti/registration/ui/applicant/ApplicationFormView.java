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
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Step 2 of the registration wizard: confirm the owner/business details
 * and propose up to 3 business names.
 */
public class ApplicationFormView extends VBox {

    public ApplicationFormView(MainApp app, Applicant applicant, Business business) {
        setSpacing(16);
        setPadding(new Insets(22, 24, 24, 24));

        TextField name1 = UiHelper.textField("First choice (required)");
        TextField name2 = UiHelper.textField("Second choice (optional)");
        TextField name3 = UiHelper.textField("Third choice (optional)");
        for (TextField field : List.of(name1, name2, name3)) {
            field.setMaxWidth(Double.MAX_VALUE);
        }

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
                    liveHint.setText("'" + text + "' is already registered.");
                } else {
                    liveHint.setText("'" + text + "' looks available.");
                }
            });
        }

        Button submitButton = UiHelper.primaryButton("Submit application");
        submitButton.setMaxWidth(Double.MAX_VALUE);
        submitButton.setOnAction(e -> handleSubmit(app, applicant, business, List.of(name1, name2, name3)));

        Button backButton = UiHelper.secondaryButton("Back");
        backButton.setOnAction(e -> app.showBusinessTypeSelection(applicant));

        VBox ownerCard = UiHelper.card(
                UiHelper.cardTitle("Business owner"),
                UiHelper.detailRow("Name", applicant.getFullName()),
                UiHelper.detailRow("Birth date", applicant.getBirthDate()
                        + " (" + applicant.getAgeOn(LocalDate.now()) + ")"),
                UiHelper.detailRow("Citizenship", applicant.getCitizenship()),
                UiHelper.detailRow("TIN", applicant.getTin()),
                UiHelper.detailRow("Address", applicant.getResidentialAddress()));

        VBox businessCard = UiHelper.card(
                UiHelper.cardTitle("Business"),
                UiHelper.detailRow("Type", business.getBusinessTypeLabel()),
                UiHelper.detailRow("Scope", business.getTerritorialScope().getDisplayName()
                        + " · " + UiHelper.money(business.getTerritorialScope().getFee())),
                UiHelper.detailRow("Address", business.getBusinessAddress()),
                UiHelper.detailRow("Activity", business.getBusinessActivity()));

        VBox left = new VBox(16, ownerCard, businessCard);
        HBox.setHgrow(left, Priority.ALWAYS);

        VBox namesCard = UiHelper.card(
                UiHelper.cardTitle("Proposed names"),
                UiHelper.labelledField("1st choice", name1),
                UiHelper.labelledField("2nd choice", name2),
                UiHelper.labelledField("3rd choice", name3),
                liveHint,
                new HBox(10, backButton, submitButton));
        namesCard.setPrefWidth(430);
        namesCard.setMinWidth(380);
        HBox.setHgrow(submitButton, Priority.ALWAYS);

        HBox columns = new HBox(16, left, namesCard);
        columns.setFillHeight(true);

        getChildren().addAll(
                UiHelper.pageHeader("Propose business names", "Up to three names; DTI staff approves one."),
                StepIndicator.forRegistration(1),
                columns);
    }

    private void handleSubmit(MainApp app, Applicant applicant, Business business, List<TextField> nameFields) {
        List<String> names = new ArrayList<>();
        for (TextField field : nameFields) {
            if (field.getText() != null && !field.getText().isBlank()) {
                names.add(field.getText().trim());
            }
        }
        if (names.isEmpty()) {
            UiHelper.showError("Business name required", "Enter at least one proposed business name.");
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
