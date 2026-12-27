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
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Renewal screen: renews the current certificate through PaymentService,
 * creating a new renewal payment record and a new 5-year certificate.
 */
public class RenewalView extends JPanel {

    public RenewalView(MainApp app, Applicant applicant, Application application) {
        setLayout(new BorderLayout(0, 12));
        setBackground(UiHelper.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 16, 16));

        Certificate cert = application.getCurrentCertificate();
        LocalDate today = LocalDate.now();

        if (cert == null) {
            JPanel top = new JPanel();
            top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
            top.setOpaque(false);
            top.add(UiHelper.pageHeader("Renew registration", "No certificate to renew."));
            add(top, BorderLayout.NORTH);
            add(backRow(app, applicant), BorderLayout.SOUTH);
            return;
        }

        boolean expired = cert.isExpiredOn(today);
        boolean due = cert.isDueForRenewalOn(today);
        double fee = cert.getTerritorialScope().getFee();
        double lateFee = app.getPaymentService().calculateLateFee(cert, today);
        double stamp = Payment.DOCUMENTARY_STAMP_TAX;

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);
        top.add(UiHelper.pageHeader("Renew registration", "Extends your certificate by 5 years."));
        top.add(Box.createVerticalStrut(2));
        top.add(StepIndicator.forRegistration(4));
        add(top, BorderLayout.NORTH);

        JPanel summaryCard = UiHelper.card(
                UiHelper.cardTitle("Renewal summary"),
                UiHelper.detailRow("Business", cert.getBusinessName()),
                UiHelper.detailRow("Certificate", cert.getCertificateNo()),
                UiHelper.detailRow("Expires", cert.getExpiryDate()
                        + (expired ? " (expired)" : due ? " (due)" : "")),
                UiHelper.amountRow("Registration fee", UiHelper.money(fee), false),
                UiHelper.amountRow("Late fee (50%)", UiHelper.money(lateFee), false),
                UiHelper.amountRow("Documentary stamp tax", UiHelper.money(stamp), false),
                UiHelper.amountRow("Total to pay", UiHelper.money(fee + lateFee + stamp), true));
        summaryCard.setPreferredSize(new Dimension(420, 360));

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

        JButton renewButton = UiHelper.primaryButton("PAY AND RENEW");
        renewButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        renewButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        renewButton.setEnabled(due);
        renewButton.addActionListener(e -> {
            PaymentMethod chosen = PaymentMethod.valueOf(methodGroup.getSelection().getActionCommand());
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

        JButton back = UiHelper.secondaryButton("BACK TO CERTIFICATES");
        back.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        back.setAlignmentX(Component.LEFT_ALIGNMENT);
        back.addActionListener(e -> app.showCertificates(applicant));

        JLabel simulatedNote = new JLabel("Simulated payment. A separate renewal payment record is created.");
        simulatedNote.setFont(UiHelper.baseFont().deriveFont(11f));
        simulatedNote.setForeground(UiHelper.MUTED);

        List<Component> paymentChildren = new ArrayList<>();
        paymentChildren.add(UiHelper.cardTitle("Payment method"));
        paymentChildren.add(UiHelper.labelledField("Choose a method", methodOptions));
        paymentChildren.add(simulatedNote);
        if (!due) {
            JLabel notDueNote = new JLabel("Renewal opens 60 days before expiry ("
                    + cert.getExpiryDate().minusDays(60) + ").");
            notDueNote.setFont(UiHelper.boldFont());
            notDueNote.setForeground(UiHelper.WARNING);
            paymentChildren.add(notDueNote);
        }
        paymentChildren.add(renewButton);
        paymentChildren.add(back);
        JPanel paymentCard = UiHelper.card(paymentChildren.toArray(new Component[0]));

        JPanel columns = new JPanel(new BorderLayout(12, 0));
        columns.setOpaque(false);
        columns.add(summaryCard, BorderLayout.WEST);
        columns.add(paymentCard, BorderLayout.CENTER);
        add(columns, BorderLayout.CENTER);
    }

    private static JPanel backRow(MainApp app, Applicant applicant) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        JButton back = UiHelper.secondaryButton("BACK TO CERTIFICATES");
        back.setPreferredSize(new Dimension(200, 30));
        back.addActionListener(e -> app.showCertificates(applicant));
        row.add(back);
        return row;
    }
}
