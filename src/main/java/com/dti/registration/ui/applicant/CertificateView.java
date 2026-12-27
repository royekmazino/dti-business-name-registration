package com.dti.registration.ui.applicant;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.Certificate;
import com.dti.registration.ui.MainApp;
import com.dti.registration.ui.components.StepIndicator;
import com.dti.registration.ui.components.UiHelper;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;

/**
 * Single certificate screen: renders the current certificate as a formal
 * printable-looking document. Read-only by design; Renew is offered when due.
 */
public class CertificateView extends JPanel {

    public CertificateView(MainApp app, Applicant applicant, Application application) {
        setLayout(new BorderLayout(0, 10));
        setBackground(UiHelper.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 16, 16));

        Certificate cert = application.getCurrentCertificate();
        if (cert == null) {
            JPanel top = new JPanel();
            top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
            top.setOpaque(false);
            top.add(UiHelper.pageHeader("Certificate", "No certificate has been issued for this application yet."));
            add(top, BorderLayout.NORTH);
            add(backButtons(app, applicant, application, false), BorderLayout.SOUTH);
            return;
        }

        LocalDate today = LocalDate.now();
        boolean expired = cert.isExpiredOn(today);
        boolean due = cert.isDueForRenewalOn(today);

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);
        top.add(UiHelper.pageHeader("Certificate of Registration",
                "Application " + application.getApplicationId()));
        top.add(Box.createVerticalStrut(2));
        top.add(StepIndicator.forRegistration(4));
        add(top, BorderLayout.NORTH);

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xC9A227), 3),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(0xE5D9AE), 1),
                        BorderFactory.createEmptyBorder(24, 28, 28, 28))));
        card.setPreferredSize(new Dimension(860, 520));

        JLabel logo = UiHelper.logoLabel(270);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(logo);
        card.add(Box.createVerticalStrut(14));

        JLabel agency = centeredLabel("Republic of the Philippines  \u00b7  Department of Trade and Industry",
                UiHelper.boldFont(), new Color(0x083A6B));
        card.add(agency);
        card.add(Box.createVerticalStrut(8));

        JLabel certTitle = centeredLabel("<html><div style='text-align:center;width:680px'>"
                + "CERTIFICATE OF BUSINESS NAME REGISTRATION</div></html>",
                UiHelper.boldFont(18f), new Color(0x0F2742));
        card.add(certTitle);
        card.add(Box.createVerticalStrut(8));

        JLabel certNo = centeredLabel("Certificate No.: " + cert.getCertificateNo(),
                UiHelper.boldFont(), new Color(0x8A6600));
        card.add(certNo);
        card.add(Box.createVerticalStrut(14));

        String statusLine = expired ? "Status: EXPIRED - renewal required (late fee applies)."
                : due ? "Status: DUE FOR RENEWAL - renewal window is open."
                : "Status: VALID";
        String bodyHtml = "<html><div style='text-align:center;width:640px'>"
                + "This certifies that the business name<br><br>"
                + "<b>" + UiHelper.escapeHtml(cert.getBusinessName()) + "</b><br><br>"
                + "owned by " + UiHelper.escapeHtml(cert.getOwnerName()) + "<br>"
                + "with territorial scope " + UiHelper.escapeHtml(cert.getTerritorialScope().getDisplayName()) + "<br>"
                + "is registered with the Department of Trade and Industry.<br><br>"
                + "Issued: " + cert.getIssueDate() + "&nbsp;&nbsp;&nbsp;&nbsp; Expires: " + cert.getExpiryDate()
                + "<br>" + statusLine + "</div></html>";
        JLabel body = centeredLabel(bodyHtml, UiHelper.baseFont().deriveFont(13f), UiHelper.TEXT);
        card.add(body);
        card.add(Box.createVerticalStrut(18));

        JLabel note = centeredLabel("Valid for 5 years \u00b7 Non-transferable \u00b7 Late renewal: +50% of fee",
                UiHelper.baseFont().deriveFont(11f), UiHelper.MUTED);
        card.add(note);

        JPanel cardWrap = new JPanel(new GridBagLayout());
        cardWrap.setOpaque(false);
        cardWrap.add(card);

        add(cardWrap, BorderLayout.CENTER);
        add(backButtons(app, applicant, application, due), BorderLayout.SOUTH);
    }

    private static JLabel centeredLabel(String text, java.awt.Font font, Color color) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setFont(font);
        label.setForeground(color);
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        return label;
    }

    private JPanel backButtons(MainApp app, Applicant applicant, Application application, boolean canRenew) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        JButton back = UiHelper.secondaryButton("BACK TO MY CERTIFICATES");
        back.setPreferredSize(new Dimension(210, 30));
        back.addActionListener(e -> app.showCertificates(applicant));
        row.add(back);
        if (canRenew) {
            JButton renew = UiHelper.primaryButton("RENEW THIS REGISTRATION");
            renew.setPreferredSize(new Dimension(210, 30));
            renew.addActionListener(e -> app.showRenewal(applicant, application));
            row.add(renew);
        }
        return row;
    }
}
