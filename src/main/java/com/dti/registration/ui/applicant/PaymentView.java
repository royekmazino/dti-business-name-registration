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
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Step 3 of the registration wizard: review the fee breakdown and record
 * the simulated payment.
 */
public class PaymentView extends VBox {

    public PaymentView(MainApp app, Applicant applicant, Application application) {
        setSpacing(16);
        setPadding(new Insets(22, 24, 24, 24));

        double fee = application.getBusiness().getTerritorialScope().getFee();
        double stamp = Payment.DOCUMENTARY_STAMP_TAX;
        boolean alreadyPaid = application.isPaid();

        VBox amountsCard = UiHelper.card(
                UiHelper.cardTitle("Amount due"),
                UiHelper.amountRow("Registration fee ("
                        + application.getBusiness().getTerritorialScope().getDisplayName() + ")",
                        UiHelper.money(fee), false),
                UiHelper.amountRow("Documentary stamp tax", UiHelper.money(stamp), false),
                UiHelper.amountRow("Total to pay", UiHelper.money(fee + stamp), true));
        amountsCard.setPrefWidth(360);
        amountsCard.setMinWidth(320);

        ToggleGroup methodGroup = new ToggleGroup();
        VBox methodOptions = new VBox(8);
        for (PaymentMethod method : PaymentMethod.values()) {
            RadioButton radio = new RadioButton(method.getDisplayName());
            radio.setUserData(method);
            radio.setToggleGroup(methodGroup);
            methodOptions.getChildren().add(radio);
        }
        methodGroup.selectToggle(methodOptions.getChildren().isEmpty() ? null
                : (Toggle) methodOptions.getChildren().get(0));

        Label simulatedNote = new Label("Simulated payment — no real charge.");
        simulatedNote.getStyleClass().add("hint-text");

        Button payButton = UiHelper.primaryButton("Pay " + UiHelper.money(fee + stamp));
        payButton.setMaxWidth(Double.MAX_VALUE);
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
                                + "\nAmount: " + UiHelper.money(payment.computeTotal()));
                app.showApplicationStatus(applicant, application.getApplicationId());
            } catch (ValidationException | IllegalArgumentException ex) {
                UiHelper.showError("Payment failed", ex.getMessage());
            }
        });

        Button statusButton = UiHelper.secondaryButton("View application status");
        statusButton.setMaxWidth(Double.MAX_VALUE);
        statusButton.setOnAction(e -> app.showApplicationStatus(applicant, application.getApplicationId()));

        Label paidNote = new Label(alreadyPaid
                ? "Paid · Ref " + application.getInitialPayment().getReferenceNo()
                + " · " + application.getInitialPayment().getPaymentDate()
                : "");
        paidNote.getStyleClass().add(alreadyPaid ? "success-text" : "hint-text");
        paidNote.setWrapText(true);

        VBox paymentCard = UiHelper.card(
                UiHelper.cardTitle("Payment method"),
                UiHelper.labelledField("Choose a method", methodOptions),
                simulatedNote,
                paidNote,
                payButton,
                statusButton);
        HBox.setHgrow(paymentCard, Priority.ALWAYS);

        HBox columns = new HBox(16, amountsCard, paymentCard);
        columns.setFillHeight(true);

        getChildren().addAll(
                UiHelper.pageHeader("Payment",
                        "Application " + application.getApplicationId() + " · "
                                + String.join(", ", application.getProposedNames())),
                StepIndicator.forRegistration(2),
                columns);
    }
}
