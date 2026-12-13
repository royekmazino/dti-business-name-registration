package com.dti.registration.ui.applicant;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.ApplicationStatus;
import com.dti.registration.ui.MainApp;
import com.dti.registration.ui.components.StatusBadge;
import com.dti.registration.ui.components.StepIndicator;
import com.dti.registration.ui.components.UiHelper;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.List;

/**
 * Applicant home screen (Phase 5): greeting, application counts, quick actions,
 * recent applications, and account summary. Counts are computed live from
 * ApplicationService every time this screen is shown (MainApp creates a
 * fresh view per navigation, so the numbers are never stale).
 */
public class ApplicantDashboardView extends VBox {

    public ApplicantDashboardView(MainApp app, Applicant applicant) {
        setSpacing(16);
        setPadding(new Insets(24));

        List<Application> applications = app.getApplicationService().getApplicationsForApplicant(applicant);
        long pending = applications.stream().filter(a -> a.getStatus() == ApplicationStatus.PENDING).count();
        long approved = applications.stream().filter(a -> a.getStatus() == ApplicationStatus.APPROVED).count();
        long rejected = applications.stream().filter(a -> a.getStatus() == ApplicationStatus.REJECTED).count();
        long dueOrExpired = applications.stream()
                .filter(a -> a.getCurrentCertificate() != null
                        && a.getCurrentCertificate().isDueForRenewalOn(LocalDate.now()))
                .count();

        getChildren().addAll(
                UiHelper.pageHeader("Welcome, " + applicant.getFullName() + "!",
                        "File a sole proprietorship registration, pay the fee, and track your application here."),
                StepIndicator.forRegistration(0),
                statsRow(applications.size(), pending, approved, rejected),
                actionsCard(app, applicant, dueOrExpired),
                recentApplicationsCard(app, applicant, applications),
                accountCard(applicant));
    }

    private HBox statsRow(long total, long pending, long approved, long rejected) {
        HBox row = new HBox(12,
                statCard("Total applications", total),
                statCard("Pending", pending),
                statCard("Approved", approved),
                statCard("Rejected", rejected));
        row.setFillHeight(true);
        return row;
    }

    private VBox statCard(String label, long value) {
        Label valueLabel = new Label(String.valueOf(value));
        String variant = switch (label) {
            case "Pending" -> "stat-value-amber";
            case "Approved" -> "stat-value-green";
            case "Rejected" -> "stat-value-red";
            default -> "stat-value-blue";
        };
        valueLabel.getStyleClass().addAll("stat-value", variant);
        Label labelLabel = new Label(label);
        labelLabel.getStyleClass().add("stat-label");
        VBox card = UiHelper.card(valueLabel, labelLabel);
        HBox.setHgrow(card, javafx.scene.layout.Priority.ALWAYS);
        return card;
    }

    private VBox actionsCard(MainApp app, Applicant applicant, long dueOrExpired) {
        Button newButton = UiHelper.primaryButton("New registration");
        newButton.setOnAction(e -> app.showBusinessTypeSelection(applicant));

        Button statusButton = UiHelper.secondaryButton("View my applications");
        statusButton.setOnAction(e -> app.showApplicationStatus(applicant));

        Button certButton = UiHelper.secondaryButton("View my certificates");
        certButton.setOnAction(e -> app.showCertificates(applicant));

        HBox buttons = new HBox(10, newButton, statusButton, certButton);

        Label dueNote = new Label(dueOrExpired > 0
                ? dueOrExpired + " certificate(s) due for renewal or already expired - open My Certificates to renew."
                : "No certificates are due for renewal right now.");
        dueNote.getStyleClass().add("hint-text");
        dueNote.setWrapText(true);

        return UiHelper.card(UiHelper.cardTitle("Quick actions"), buttons, dueNote);
    }

    private VBox recentApplicationsCard(MainApp app, Applicant applicant, List<Application> applications) {
        VBox card = UiHelper.card(UiHelper.cardTitle("Recent applications"));
        if (applications.isEmpty()) {
            Label empty = new Label("You have not filed any applications yet. Start with \"New registration\".");
            empty.getStyleClass().add("hint-text");
            card.getChildren().add(empty);
            return card;
        }
        applications.stream().limit(3).forEach(application -> {
            Label names = new Label(String.join("  ·  ", application.getProposedNames()));
            names.getStyleClass().add("readonly-value");
            Label meta = new Label("Submitted " + application.getDateSubmitted()
                    + "  ·  " + application.getBusiness().getTerritorialScope().getDisplayName()
                    + "  ·  " + (application.isPaid() ? "Paid " + UiHelper.money(application.getInitialPayment().computeTotal()) : "Not paid yet"));
            meta.getStyleClass().add("hint-text");
            HBox row = new HBox(10, new VBox(2, names, meta), new StatusBadge(application.getStatus()));
            row.setSpacing(12);
            card.getChildren().add(row);
        });
        return card;
    }

    private VBox accountCard(Applicant applicant) {
        GridPane grid = new GridPane();
        grid.setHgap(24);
        grid.setVgap(8);
        grid.add(UiHelper.readonlyField("Username", applicant.getUsername()), 0, 0);
        grid.add(UiHelper.readonlyField("Date of birth",
                applicant.getBirthDate() + " (age " + applicant.getAgeOn(LocalDate.now()) + ")"), 1, 0);
        grid.add(UiHelper.readonlyField("Citizenship", applicant.getCitizenship()), 0, 1);
        grid.add(UiHelper.readonlyField("TIN", applicant.getTin()), 1, 1);
        grid.add(UiHelper.readonlyField("Residential address", applicant.getResidentialAddress()), 0, 2);
        return UiHelper.card(UiHelper.cardTitle("Your account information"), grid);
    }
}
