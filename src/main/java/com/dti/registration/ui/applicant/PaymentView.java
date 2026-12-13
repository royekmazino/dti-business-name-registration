package com.dti.registration.ui.applicant;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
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
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Step 3 of the registration wizard (Phase 5): pay the registration fee.
 *
 * <p>The breakdown uses the single sources of truth: the scope fee comes from
 * {@code TerritorialScope} (via the business) and the stamp tax from
 * {@code Payment.DOCUMENTARY_STAMP_TAX}. Payment itself is simulated by
 * PaymentService — choosing a method records the payment instantly.</p>
 */
public class PaymentView extends VBox {

    public PaymentView(MainApp app, Applicant applicant, Application application) {
        setSpacing(16);
        setPadding(new Insets(24));

        double fee = application.getBusiness().getTerritorialScope().getFee();
        double stamp = Payment.DOCUMENTARY_STAMP_TAX;
        boolean alreadyPaid = application.isPaid();

        Label breakdown = new Label(
                "Registration fee (" + application.getBusiness().getTerritorialScope().getDisplayName() + "):  "
                        + UiHelper.money(fee) + "\n"
                        + "Documentary stamp tax:  " + UiHelper.money(stamp) + "\n"
                        + "Total to pay:  " + UiHelper.money(fee + stamp));
        breakdown.getStyleClass().add("readonly-value");

        ToggleGroup methodGroup = new ToggleGroup();
        VBox methodOptions = new VBox(6);
        for (PaymentMethod method : PaymentMethod.values()) {
            RadioButton radio = new RadioButton(method.getDisplayName());
            radio.setUserData(method);
            radio.setToggleGroup(methodGroup);
            methodOptions.getChildren().add(radio);
        }
        methodGroup.selectToggle(methodOptions.getChildren().isEmpty() ? null
                : ((javafx.scene.control.Toggle) methodOptions.getChildren().get(0)));

        Label simulatedNote = new Label("This is a simulated payment for coursework - no real charge will be made.");
        simulatedNote.getStyleClass().add("hint-text");

        Button payButton = UiHelper.primaryButton("Pay " + UiHelper.money(fee + stamp));
        payButton.setDisable(alreadyPaid);
        payButton.setOnAction(e -> {
            PaymentMethod chosen = (PaymentMethod) methodGroup.getSelectedToggle().getUserData();
            if (!UiHelper.confirm("Confirm payment",
                    "Pay " + UiHelper.money(fee + stamp) + " via " + chosen.getDisplayName() + "?\n"
                            + "(Simulated - no real charge.)")) {
                return;
            }
            try {
                Payment payment = app.getPaymentService().payInitial(application, chosen);
                UiHelper.showInfo("Payment recorded",
                        "Payment successful (simulated).\nReference: " + payment.getReferenceNo()
                                + "\nAmount: " + UiHelper.money(payment.computeTotal())
                                + "\n\nYour application will now be reviewed by DTI staff.");
                app.showApplicationStatus(applicant, application.getApplicationId());
            } catch (ValidationException | IllegalArgumentException ex) {
                UiHelper.showError("Payment failed", ex.getMessage());
            }
        });

        Button statusButton = UiHelper.secondaryButton("View application status");
        statusButton.setOnAction(e -> app.showApplicationStatus(applicant, application.getApplicationId()));

        Label paidNote = new Label(alreadyPaid
                ? "Already paid. Reference: " + application.getInitialPayment().getReferenceNo()
                + " on " + application.getInitialPayment().getPaymentDate()
                + " (" + UiHelper.money(application.getInitialPayment().computeTotal()) + ")."
                : "");
        paidNote.getStyleClass().add(alreadyPaid ? "success-text" : "hint-text");
        paidNote.setWrapText(true);

        HBox buttons = new HBox(10, payButton, statusButton);

        getChildren().addAll(
                UiHelper.pageHeader("Pay the registration fee",
                        "Application " + application.getApplicationId() + " - "
                                + String.join(", ", application.getProposedNames())),
                StepIndicator.forRegistration(2),
                UiHelper.card(
                        UiHelper.cardTitle("Amount due"),
                        breakdown,
                        UiHelper.labelledField("Payment method", methodOptions),
                        simulatedNote,
                        paidNote,
                        buttons));
    }
}
