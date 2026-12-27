package com.dti.registration.ui.applicant;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.ApplicationStatus;
import com.dti.registration.model.Certificate;
import com.dti.registration.ui.MainApp;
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

/** "My Certificates" — compact rows with status and View / Renew actions. */
public class CertificatesView extends VBox {

    public CertificatesView(MainApp app, Applicant applicant) {
        setSpacing(16);
        setPadding(new Insets(22, 24, 24, 24));

        List<Application> approved = app.getApplicationService().getApplicationsForApplicant(applicant).stream()
                .filter(a -> a.getStatus() == ApplicationStatus.APPROVED && a.getCurrentCertificate() != null)
                .toList();

        VBox list = UiHelper.card(UiHelper.cardTitle("Your certificates"));
        if (approved.isEmpty()) {
            Label empty = new Label("No certificates yet. They are issued after approval.");
            empty.getStyleClass().add("hint-text");
            list.getChildren().add(empty);
        }
        for (Application application : approved) {
            list.getChildren().add(certificateRow(app, applicant, application));
        }

        getChildren().addAll(
                UiHelper.pageHeader("My Certificates",
                        "Valid for 5 years · non-transferable · renew up to 60 days before expiry."),
                list);
    }

    private HBox certificateRow(MainApp app, Applicant applicant, Application application) {
        Certificate cert = application.getCurrentCertificate();
        LocalDate today = LocalDate.now();
        boolean expired = cert.isExpiredOn(today);
        boolean due = cert.isDueForRenewalOn(today);

        Label heading = new Label(cert.getBusinessName());
        heading.getStyleClass().add("info-value");
        Label meta = new Label(cert.getCertificateNo() + " · " + cert.getTerritorialScope().getDisplayName()
                + " · Expires " + cert.getExpiryDate());
        meta.getStyleClass().add("hint-text");
        meta.setWrapText(true);
        Label state = new Label(expired ? "Expired — renew now (late fee applies)."
                : due ? "Due for renewal." : "Valid");
        state.getStyleClass().add(expired ? "error-text" : due ? "warning-text" : "success-text");

        VBox info = new VBox(2, heading, meta, state);
        HBox.setHgrow(info, Priority.ALWAYS);

        Button viewButton = UiHelper.primaryButton("View");
        viewButton.setOnAction(e -> app.showCertificate(applicant, application));
        HBox actions = new HBox(8, viewButton);
        if (due) {
            Button renewButton = UiHelper.secondaryButton("Renew");
            renewButton.setOnAction(e -> app.showRenewal(applicant, application));
            actions.getChildren().add(renewButton);
        }
        actions.setAlignment(Pos.CENTER_RIGHT);

        HBox row = new HBox(12, info, actions);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("inner-section");
        return row;
    }
}
