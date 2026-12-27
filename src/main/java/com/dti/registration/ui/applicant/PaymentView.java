package com.dti.registration.ui.applicant;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.Payment;
import com.dti.registration.model.PaymentMethod;
import com.dti.registration.service.ValidationException;
import com.dti.registration.ui.MainApp;
import com.dti.registration.ui.components.StepIndicator;
import com.dti.registration.ui.components.UiHelper;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;

/**
 * Step 3 of the registration wizard: review the fee breakdown and record
 * the simulated payment.
 */
public class PaymentView extends JPanel {

    public PaymentView(MainApp app, Applicant applicant, Application application) {
        setLayout(new BorderLayout(0, 12));
        setBackground(UiHelper.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 16, 16));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);
        top.add(UiHelper.pageHeader("Payment",
                "Application " + application.getApplicationId() + " \u00b7 "
                        + String.join(", ", application.getProposedNames())));
        top.add(Box.createVerticalStrut(2));
        top.add(StepIndicator.forRegistration(2));
        add(top, BorderLayout.NORTH);

        double fee = application.getBusiness().getTerritorialScope().getFee();
        double stamp = Payment.DOCUMENTARY_STAMP_TAX;
        boolean alreadyPaid = application.isPaid();

        JPanel amountsCard = UiHelper.card(
                UiHelper.cardTitle("Amount due"),
                UiHelper.amountRow("Registration fee ("
                        + application.getBusiness().getTerritorialScope().getDisplayName() + ")",
                        UiHelper.money(fee), false),
                UiHelper.amountRow("Documentary stamp tax", UiHelper.money(stamp), false),
                UiHelper.amountRow("Total to pay", UiHelper.money(fee + stamp), true));
        amountsCard.setPreferredSize(new Dimension(360, 300));

        ButtonGroup methodGroup = new ButtonGroup();
        JPanel methodOptions = new JPanel();
        methodOptions.setLayout(new BoxLayout(methodOptions, BoxLayout.Y_AXIS));
        methodOptions.setOpaque(false);
        for (PaymentMethod method : PaymentMethod.values()) {
            JRadioButton radio = new JRadioButton(method.getDisplayName());
            radio.setFont(UiHelper.baseFont());
            radio.setOpaque(false);
            radio.setActionCommand(method.name());
            radio.setAlignmentX(Component.LEFT_ALIGNMENT);
            methodGroup.add(radio);
            methodOptions.add(radio);
            methodOptions.add(Box.createVerticalStrut(4));
        }
        if (methodOptions.getComponentCount() > 0) {
            ((JRadioButton) methodOptions.getComponent(0)).setSelected(true);
        }

        JLabel simulatedNote = new JLabel("Simulated payment \u2014 no real charge.");
        simulatedNote.setFont(UiHelper.baseFont());
        simulatedNote.setForeground(UiHelper.MUTED);

        JButton payButton = UiHelper.primaryButton("PAY " + UiHelper.money(fee + stamp));
        payButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        payButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        payButton.setEnabled(!alreadyPaid);
        payButton.addActionListener(e -> {
            PaymentMethod chosen = PaymentMethod.valueOf(methodGroup.getSelection().getActionCommand());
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

        JButton statusButton = UiHelper.secondaryButton("View application status");
        statusButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        statusButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        statusButton.addActionListener(e ->
                app.showApplicationStatus(applicant, application.getApplicationId()));

        JLabel paidNote = new JLabel(alreadyPaid
                ? "Paid \u00b7 Ref " + application.getInitialPayment().getReferenceNo()
                + " \u00b7 " + application.getInitialPayment().getPaymentDate()
                : " ");
        paidNote.setFont(UiHelper.boldFont());
        paidNote.setForeground(alreadyPaid ? UiHelper.SUCCESS : UiHelper.MUTED);

        JPanel paymentCard = UiHelper.card(
                UiHelper.cardTitle("Payment method"),
                UiHelper.labelledField("Choose a method", methodOptions),
                simulatedNote,
                paidNote,
                payButton,
                statusButton);

        JPanel columns = new JPanel(new BorderLayout(12, 0));
        columns.setOpaque(false);
        columns.add(amountsCard, BorderLayout.WEST);
        columns.add(paymentCard, BorderLayout.CENTER);
        add(columns, BorderLayout.CENTER);
    }
}
