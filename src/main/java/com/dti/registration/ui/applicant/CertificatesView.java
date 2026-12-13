package com.dti.registration.ui.applicant;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.ApplicationStatus;
import com.dti.registration.model.Certificate;
import com.dti.registration.ui.MainApp;
import com.dti.registration.ui.components.UiHelper;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.List;

/**
 * "My Certificates" list screen (Phase 5): one card per approved registration,
 * with validity, due/expired warnings, and View / Renew actions.
 */
public class CertificatesView extends VBox {

    public CertificatesView(MainApp app, Applicant applicant) {
        setSpacing(16);
        setPadding(new Insets(24));

        List<Application> approved = app.getApplicationService().getApplicationsForApplicant(applicant).stream()
                .filter(a -> a.getStatus() == ApplicationStatus.APPROVED && a.getCurrentCertificate() != null)
                .toList();

        VBox list = UiHelper.card(UiHelper.cardTitle("Your certificates"));
        if (approved.isEmpty()) {
            Label empty = new Label("No certificates yet. Certificates are issued after DTI staff approve a paid application.");
            empty.getStyleClass().add("hint-text");
            empty.setWrapText(true);
            list.getChildren().add(empty);
        }
        for (Application application : approved) {
            list.getChildren().add(certificateRow(app, applicant, application));
        }

        getChildren().addAll(
                UiHelper.pageHeader("My Certificates",
                        "Business name registrations are valid for 5 years and cannot be transferred. "
                                + "Renewal opens 60 days before expiry; late renewal adds 50% of the fee."),
                list);
    }

    private VBox certificateRow(MainApp app, Applicant applicant, Application application) {
        Certificate cert = application.getCurrentCertificate();
        LocalDate today = LocalDate.now();
        boolean expired = cert.isExpiredOn(today);
        boolean due = cert.isDueForRenewalOn(today);

        Label heading = new Label(cert.getBusinessName() + "  (" + cert.getCertificateNo() + ")");
        heading.getStyleClass().add("readonly-value");

        Label meta = new Label("Owner: " + cert.getOwnerName()
                + "  ·  Scope: " + cert.getTerritorialScope().getDisplayName()
                + "  ·  Issued " + cert.getIssueDate() + "  ·  Expires " + cert.getExpiryDate());
        meta.getStyleClass().add("hint-text");
        meta.setWrapText(true);

        Label state = new Label(expired
                ? "EXPIRED - renew now to avoid losing the registration (late fee applies)."
                : due
                ? "Due for renewal soon (window is open)."
                : "Valid");
        state.getStyleClass().add(expired ? "error-text" : due ? "warning-text" : "success-text");

        Button viewButton = UiHelper.primaryButton("View certificate");
        viewButton.setOnAction(e -> app.showCertificate(applicant, application));

        HBox actions = new HBox(10, viewButton);
        if (due) {
            Button renewButton = UiHelper.secondaryButton("Renew registration");
            renewButton.setOnAction(e -> app.showRenewal(applicant, application));
            actions.getChildren().add(renewButton);
        }

        VBox row = new VBox(4, heading, meta, state, actions);
        row.getStyleClass().add("inner-section");
        return row;
    }
}
