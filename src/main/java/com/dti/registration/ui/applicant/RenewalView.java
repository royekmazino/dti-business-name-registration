package com.dti.registration.ui.applicant;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.Certificate;
import com.dti.registration.model.Payment;
import com.dti.registration.model.PaymentMethod;
import com.dti.registration.service.ValidationException;
import com.dti.registration.ui.MainApp;
import com.dti.registration.ui.components.StepIndicator;
import com.dti.registration.ui.components.UiHelper;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;

/**
 * Renewal screen: renews the current certificate through PaymentService,
 * creating a new renewal payment record and a new 5-year certificate.
 */
public class RenewalView extends VBox {

    public RenewalView(MainApp app, Applicant applicant, Application application) {
        setSpacing(16);
        setPadding(new Insets(22, 24, 24, 24));

        Certificate cert = application.getCurrentCertificate();
        LocalDate today = LocalDate.now();

        if (cert == null) {
            getChildren().addAll(
                    UiHelper.pageHeader("Renew registration", "No certificate to renew."),
                    backRow(app, applicant));
            return;
        }

        boolean expired = cert.isExpiredOn(today);
        boolean due = cert.isDueForRenewalOn(today);
        double fee = cert.getTerritorialScope().getFee();
        double lateFee = app.getPaymentService().calculateLateFee(cert, today);
        double stamp = Payment.DOCUMENTARY_STAMP_TAX;

        VBox summaryCard = UiHelper.card(
                UiHelper.cardTitle("Renewal summary"),
                UiHelper.detailRow("Business", cert.getBusinessName()),
                UiHelper.detailRow("Certificate", cert.getCertificateNo()),
                UiHelper.detailRow("Expires", cert.getExpiryDate()
                        + (expired ? " (expired)" : due ? " (due)" : "")),
                UiHelper.amountRow("Registration fee", UiHelper.money(fee), false),
                UiHelper.amountRow("Late fee (50%)", UiHelper.money(lateFee), false),
                UiHelper.amountRow("Documentary stamp tax", UiHelper.money(stamp), false),
                UiHelper.amountRow("Total to pay", UiHelper.money(fee + lateFee + stamp), true));
        summaryCard.setPrefWidth(420);
        summaryCard.setMinWidth(360);

        ToggleGroup methodGroup = new ToggleGroup();
        VBox methodOptions = new VBox(8);
        for (PaymentMethod method : PaymentMethod.values()) {
            RadioButton radio = new RadioButton(method.getDisplayName());
            radio.setUserData(method);
            radio.setToggleGroup(methodGroup);
            methodOptions.getChildren().add(radio);
        }
        if (!methodOptions.getChildren().isEmpty()) {
            methodGroup.selectToggle((Toggle) methodOptions.getChildren().get(0));
        }

        Button renewButton = UiHelper.primaryButton("Pay and renew");
        renewButton.setMaxWidth(Double.MAX_VALUE);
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
                Application fresh = app.getApplicationService().findApplicationById(application.getApplicationId());
                String ref = fresh != null && fresh.getLatestPayment() != null
                        ? fresh.getLatestPayment().getReferenceNo() : "-";
                UiHelper.showInfo("Registration renewed",
                        "New certificate: " + renewed.getCertificateNo() + "\n"
                                + "Valid until: " + renewed.getExpiryDate() + "\n"
                                + "Payment reference: " + ref);
                app.showCertificate(applicant, fresh != null ? fresh : application);
            } catch (ValidationException | IllegalArgumentException ex) {
                UiHelper.showError("Renewal failed", ex.getMessage());
            }
        });

        Label notDueNote = new Label(due ? "" :
                "Renewal opens 60 days before expiry ("
                        + cert.getExpiryDate().minusDays(60) + ").");
        notDueNote.getStyleClass().add("warning-text");
        notDueNote.setWrapText(true);
        notDueNote.setVisible(!due);
        notDueNote.setManaged(!due);

        Label simulatedNote = new Label("Simulated payment. A separate renewal payment record is created.");
        simulatedNote.getStyleClass().add("hint-text");
        simulatedNote.setWrapText(true);

        Button back = UiHelper.secondaryButton("Back to certificates");
        back.setMaxWidth(Double.MAX_VALUE);
        back.setOnAction(e -> app.showCertificates(applicant));

        VBox paymentCard = UiHelper.card(
                UiHelper.cardTitle("Payment method"),
                UiHelper.labelledField("Choose a method", methodOptions),
                simulatedNote,
                notDueNote,
                renewButton,
                back);
        HBox.setHgrow(paymentCard, Priority.ALWAYS);

        HBox columns = new HBox(16, summaryCard, paymentCard);
        columns.setFillHeight(true);

        getChildren().addAll(
                UiHelper.pageHeader("Renew registration", "Extends your certificate by 5 years."),
                StepIndicator.forRegistration(4),
                columns);
    }

    private static HBox backRow(MainApp app, Applicant applicant) {
        Button back = UiHelper.secondaryButton("Back to certificates");
        back.setOnAction(e -> app.showCertificates(applicant));
        return new HBox(back);
    }
}
