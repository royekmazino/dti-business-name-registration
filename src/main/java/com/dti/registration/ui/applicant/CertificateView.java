package com.dti.registration.ui.applicant;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.Certificate;
import com.dti.registration.ui.MainApp;
import com.dti.registration.ui.components.StepIndicator;
import com.dti.registration.ui.components.UiHelper;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;

/**
 * Single certificate screen (Phase 5): renders the current certificate as a
 * printable-looking document card. Read-only by design — a certificate is an
 * immutable snapshot, and this screen offers Renew (when due) but never
 * edit or transfer.
 */
public class CertificateView extends VBox {

    public CertificateView(MainApp app, Applicant applicant, Application application) {
        setSpacing(16);
        setPadding(new javafx.geometry.Insets(24));

        Certificate cert = application.getCurrentCertificate();
        if (cert == null) {
            getChildren().addAll(
                    UiHelper.pageHeader("Certificate", "No certificate has been issued for this application yet."),
                    backButtons(app, applicant, application, false));
            return;
        }

        LocalDate today = LocalDate.now();
        boolean expired = cert.isExpiredOn(today);
        boolean due = cert.isDueForRenewalOn(today);

        Label agency = new Label("Republic of the Philippines  ·  Department of Trade and Industry");
        agency.getStyleClass().add("certificate-agency");
        agency.setAlignment(Pos.CENTER);

        Label certTitle = new Label("CERTIFICATE OF BUSINESS NAME REGISTRATION");
        certTitle.getStyleClass().add("certificate-title");
        certTitle.setWrapText(true);

        Label certNo = new Label("Certificate No.: " + cert.getCertificateNo());
        certNo.getStyleClass().add("certificate-no");

        Label body = new Label(
                "This certifies that the business name\n\n"
                        + cert.getBusinessName() + "\n\n"
                        + "owned by " + cert.getOwnerName() + "\n"
                        + "with territorial scope " + cert.getTerritorialScope().getDisplayName() + "\n"
                        + "is registered with the Department of Trade and Industry.\n\n"
                        + "Issued: " + cert.getIssueDate() + "      Expires: " + cert.getExpiryDate() + "\n"
                        + (expired ? "Status: EXPIRED - renewal required (late fee applies)."
                        : due ? "Status: DUE FOR RENEWAL - renewal window is open."
                        : "Status: VALID"));
        body.getStyleClass().add("certificate-body");
        body.setWrapText(true);
        body.setAlignment(Pos.CENTER);

        Label note = new Label("This registration is valid for five (5) years and cannot be transferred "
                + "to another owner. Renewal may be filed within the last 60 days of validity; "
                + "late renewal adds 50% of the registration fee.");
        note.getStyleClass().add("hint-text");
        note.setWrapText(true);

        VBox certificateCard = new VBox(12, UiHelper.logoPlate(270), agency, certTitle, certNo, body, note);
        certificateCard.getStyleClass().add("certificate-card");
        certificateCard.setAlignment(Pos.CENTER);
        certificateCard.setPadding(new javafx.geometry.Insets(32));

        getChildren().addAll(
                UiHelper.pageHeader("Certificate of Registration",
                        "Application " + application.getApplicationId()),
                StepIndicator.forRegistration(4),
                certificateCard,
                backButtons(app, applicant, application, due));
    }

    private HBox backButtons(MainApp app, Applicant applicant, Application application, boolean canRenew) {
        Button back = UiHelper.secondaryButton("Back to my certificates");
        back.setOnAction(e -> app.showCertificates(applicant));
        HBox row = new HBox(10, back);
        if (canRenew) {
            Button renew = UiHelper.primaryButton("Renew this registration");
            renew.setOnAction(e -> app.showRenewal(applicant, application));
            row.getChildren().add(renew);
        }
        return row;
    }
}
