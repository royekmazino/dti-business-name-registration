package com.dti.registration.ui.applicant;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.ApplicationStatus;
import com.dti.registration.ui.MainApp;
import com.dti.registration.ui.components.StatusBadge;
import com.dti.registration.ui.components.UiHelper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.List;

/**
 * Applicant home screen: greeting, application counts, quick actions,
 * recent applications, and a compact account summary in a landscape
 * two-column layout.
 */
public class ApplicantDashboardView extends VBox {

    public ApplicantDashboardView(MainApp app, Applicant applicant) {
        setSpacing(16);
        setPadding(new Insets(22, 24, 24, 24));

        List<Application> applications = app.getApplicationService().getApplicationsForApplicant(applicant);
        long pending = applications.stream().filter(a -> a.getStatus() == ApplicationStatus.PENDING).count();
        long approved = applications.stream().filter(a -> a.getStatus() == ApplicationStatus.APPROVED).count();
        long rejected = applications.stream().filter(a -> a.getStatus() == ApplicationStatus.REJECTED).count();
        long dueOrExpired = applications.stream()
                .filter(a -> a.getCurrentCertificate() != null
                        && a.getCurrentCertificate().isDueForRenewalOn(LocalDate.now()))
                .count();

        VBox recent = recentApplicationsCard(applications);
        VBox right = new VBox(16, actionsCard(app, applicant, dueOrExpired), accountCard(applicant));
        right.setPrefWidth(340);
        right.setMinWidth(300);
        HBox.setHgrow(recent, Priority.ALWAYS);

        HBox columns = new HBox(16, recent, right);
        columns.setFillHeight(true);

        getChildren().addAll(
                UiHelper.pageHeader("Welcome, " + applicant.getFullName(),
                        "Manage your business name registrations."),
                statsRow(applications.size(), pending, approved, rejected),
                columns);
    }

    private HBox statsRow(long total, long pending, long approved, long rejected) {
        HBox row = new HBox(12,
                statCard("Total", total),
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
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private VBox actionsCard(MainApp app, Applicant applicant, long dueOrExpired) {
        Button newButton = UiHelper.primaryButton("New registration");
        newButton.setMaxWidth(Double.MAX_VALUE);
        newButton.setOnAction(e -> app.showBusinessTypeSelection(applicant));

        Button statusButton = UiHelper.secondaryButton("My applications");
        statusButton.setOnAction(e -> app.showApplicationStatus(applicant));

        Button certButton = UiHelper.secondaryButton("My certificates");
        certButton.setOnAction(e -> app.showCertificates(applicant));

        HBox secondary = new HBox(8, statusButton, certButton);
        HBox.setHgrow(statusButton, Priority.ALWAYS);
        HBox.setHgrow(certButton, Priority.ALWAYS);
        statusButton.setMaxWidth(Double.MAX_VALUE);
        certButton.setMaxWidth(Double.MAX_VALUE);

        VBox card = UiHelper.card(UiHelper.cardTitle("Quick actions"), newButton, secondary);
        if (dueOrExpired > 0) {
            Label dueNote = new Label(dueOrExpired + " certificate(s) due for renewal");
            dueNote.getStyleClass().add("warning-text");
            dueNote.setWrapText(true);
            card.getChildren().add(dueNote);
        }
        return card;
    }

    private VBox recentApplicationsCard(List<Application> applications) {
        VBox card = UiHelper.card(UiHelper.cardTitle("Recent applications"));
        if (applications.isEmpty()) {
            Label empty = new Label("No applications yet.");
            empty.getStyleClass().add("hint-text");
            card.getChildren().add(empty);
            return card;
        }
        applications.stream().limit(4).forEach(application -> {
            Label names = new Label(String.join(" · ", application.getProposedNames()));
            names.getStyleClass().add("info-value");
            Label meta = new Label(application.getDateSubmitted()
                    + "  ·  " + application.getBusiness().getTerritorialScope().getDisplayName()
                    + "  ·  " + (application.isPaid() ? "Paid" : "Unpaid"));
            meta.getStyleClass().add("hint-text");

            VBox info = new VBox(2, names, meta);
            HBox.setHgrow(info, Priority.ALWAYS);
            HBox row = new HBox(12, info, new StatusBadge(application.getStatus()));
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("list-row");
            card.getChildren().add(row);
        });
        return card;
    }

    private VBox accountCard(Applicant applicant) {
        VBox rows = new VBox(6,
                UiHelper.detailRow("Username", applicant.getUsername()),
                UiHelper.detailRow("Birth date", applicant.getBirthDate()
                        + " (" + applicant.getAgeOn(LocalDate.now()) + ")"),
                UiHelper.detailRow("Citizenship", applicant.getCitizenship()),
                UiHelper.detailRow("TIN", applicant.getTin()),
                UiHelper.detailRow("Address", applicant.getResidentialAddress()));
        return UiHelper.card(UiHelper.cardTitle("Account"), rows);
    }
}
