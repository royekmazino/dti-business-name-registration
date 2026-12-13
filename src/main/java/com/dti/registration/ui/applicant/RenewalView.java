package com.dti.registration.ui.applicant;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.Certificate;
import com.dti.registration.model.PaymentMethod;
import com.dti.registration.service.ValidationException;
import com.dti.registration.ui.MainApp;
import com.dti.registration.ui.components.StepIndicator;
import com.dti.registration.ui.components.UiHelper;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;

/**
 * Renewal screen (Phase 5). Renews the CURRENT certificate through
 * PaymentService, which creates a NEW renewal payment record and a NEW
 * certificate valid for another 5 years. Late fee (50% of the registration
 * fee, only when the old certificate has already expired) is shown before
 * the user confirms — no surprises.
 */
public class RenewalView extends VBox {

    public RenewalView(MainApp app, Applicant applicant, Application application) {
        setSpacing(16);
        setPadding(new Insets(24));

        Certificate cert = application.getCurrentCertificate();
        LocalDate today = LocalDate.now();

        if (cert == null) {
            getChildren().addAll(
                    UiHelper.pageHeader("Renew registration", "This application has no certificate to renew."),
                    backRow(app, applicant));
            return;
        }

        boolean expired = cert.isExpiredOn(today);
        boolean due = cert.isDueForRenewalOn(today);
        double fee = cert.getTerritorialScope().getFee();
        double lateFee = app.getPaymentService().calculateLateFee(cert, today);
        double stamp = com.dti.registration.model.Payment.DOCUMENTARY_STAMP_TAX;

        Label breakdown = new Label(
                "Certificate: " + cert.getCertificateNo() + " - " + cert.getBusinessName() + "\n"
                        + "Expires: " + cert.getExpiryDate()
                        + (expired ? " (EXPIRED - late renewal)" : due ? " (renewal window open)" : " (not due yet)") + "\n\n"
                        + "Registration fee:  " + UiHelper.money(fee) + "\n"
                        + "Late fee (50% of fee, only if expired):  " + UiHelper.money(lateFee) + "\n"
                        + "Documentary stamp tax:  " + UiHelper.money(stamp) + "\n"
                        + "Total to pay:  " + UiHelper.money(fee + lateFee + stamp));
        breakdown.getStyleClass().add("readonly-value");
        breakdown.setWrapText(true);

        ToggleGroup methodGroup = new ToggleGroup();
        VBox methodOptions = new VBox(6);
        for (PaymentMethod method : PaymentMethod.values()) {
            RadioButton radio = new RadioButton(method.getDisplayName());
            radio.setUserData(method);
            radio.setToggleGroup(methodGroup);
            methodOptions.getChildren().add(radio);
        }
        if (!methodOptions.getChildren().isEmpty()) {
            methodGroup.selectToggle((javafx.scene.control.Toggle) methodOptions.getChildren().get(0));
        }

        Button renewButton = UiHelper.primaryButton("Pay and renew");
        renewButton.setDisable(!due);
        renewButton.setOnAction(e -> {
            PaymentMethod chosen = (PaymentMethod) methodGroup.getSelectedToggle().getUserData();
            if (!UiHelper.confirm("Confirm renewal",
                    "Renew " + cert.getBusinessName() + " for another 5 years?\n"
                            + "Total: " + UiHelper.money(fee + lateFee + stamp) + " (simulated payment)")) {
                return;
            }
            try {
                Certificate renewed = app.getPaymentService().renewCertificate(application, chosen);
                // In remote mode our local copy is stale - fetch the server's fresh copy
                // (in local mode this simply returns the same up-to-date application).
                Application fresh = app.getApplicationService().findApplicationById(application.getApplicationId());
                String ref = fresh != null && fresh.getLatestPayment() != null
                        ? fresh.getLatestPayment().getReferenceNo() : "-";
                UiHelper.showInfo("Registration renewed",
                        "Your registration has been renewed.\n"
                                + "New certificate: " + renewed.getCertificateNo() + "\n"
                                + "Valid until: " + renewed.getExpiryDate() + "\n"
                                + "Payment reference: " + ref);
                app.showCertificate(applicant, fresh != null ? fresh : application);
            } catch (ValidationException | IllegalArgumentException ex) {
                UiHelper.showError("Renewal failed", ex.getMessage());
            }
        });

        Label notDueNote = new Label(due ? "" :
                "Renewal opens 60 days before expiry (" + cert.getExpiryDate().minusDays(60) + ").");
        notDueNote.getStyleClass().add("warning-text");

        Label simulatedNote = new Label("Simulated payment - no real charge will be made, "
                + "but a separate renewal payment record is created (your first payment stays on record).");
        simulatedNote.getStyleClass().add("hint-text");
        simulatedNote.setWrapText(true);

        HBox buttons = new HBox(10, renewButton, backRow(app, applicant));

        getChildren().addAll(
                UiHelper.pageHeader("Renew registration",
                        "A renewal creates a new payment record and a new certificate valid for 5 years."),
                StepIndicator.forRegistration(4),
                UiHelper.card(
                        UiHelper.cardTitle("Renewal payment"),
                        breakdown,
                        UiHelper.labelledField("Payment method", methodOptions),
                        simulatedNote,
                        notDueNote,
                        buttons));
    }

    private static HBox backRow(MainApp app, Applicant applicant) {
        Button back = UiHelper.secondaryButton("Back to my certificates");
        back.setOnAction(e -> app.showCertificates(applicant));
        return new HBox(back);
    }
}
