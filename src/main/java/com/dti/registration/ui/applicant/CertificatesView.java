package com.dti.registration.ui.applicant;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.ApplicationStatus;
import com.dti.registration.model.Certificate;
import com.dti.registration.ui.MainApp;
import com.dti.registration.ui.components.UiHelper;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.List;

/** "My Certificates" — plain rows with status and View / Renew actions. */
public class CertificatesView extends JPanel {

    public CertificatesView(MainApp app, Applicant applicant) {
        setLayout(new BorderLayout(0, 12));
        setBackground(UiHelper.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 16, 16));

        add(UiHelper.pageHeader("My Certificates",
                "Valid for 5 years \u00b7 non-transferable \u00b7 renew up to 60 days before expiry."),
                BorderLayout.NORTH);

        List<Application> approved = app.getApplicationService().getApplicationsForApplicant(applicant).stream()
                .filter(a -> a.getStatus() == ApplicationStatus.APPROVED && a.getCurrentCertificate() != null)
                .toList();

        JPanel list = UiHelper.card(UiHelper.cardTitle("Your certificates"));
        if (approved.isEmpty()) {
            JLabel empty = new JLabel("No certificates yet. They are issued after approval.");
            empty.setFont(UiHelper.baseFont());
            empty.setForeground(UiHelper.MUTED);
            list.add(Box.createVerticalStrut(8));
            UiHelper.addRow(list, empty);
        }
        boolean first = true;
        for (Application application : approved) {
            if (!first) {
                list.add(Box.createVerticalStrut(8));
            }
            first = false;
            UiHelper.addRow(list, certificateRow(app, applicant, application));
        }
        add(list, BorderLayout.CENTER);
    }

    private JPanel certificateRow(MainApp app, Applicant applicant, Application application) {
        Certificate cert = application.getCurrentCertificate();
        LocalDate today = LocalDate.now();
        boolean expired = cert.isExpiredOn(today);
        boolean due = cert.isDueForRenewalOn(today);

        JLabel heading = new JLabel(cert.getBusinessName());
        heading.setFont(UiHelper.boldFont());
        JLabel meta = new JLabel(cert.getCertificateNo() + " \u00b7 "
                + cert.getTerritorialScope().getDisplayName() + " \u00b7 Expires " + cert.getExpiryDate());
        meta.setFont(UiHelper.baseFont().deriveFont(11f));
        meta.setForeground(UiHelper.MUTED);
        JLabel state = new JLabel(expired ? "Expired \u2014 renew now (late fee applies)."
                : due ? "Due for renewal." : "Valid");
        state.setFont(UiHelper.boldFont());
        state.setForeground(expired ? UiHelper.ERROR : due ? UiHelper.WARNING : UiHelper.SUCCESS);

        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);
        info.add(heading);
        info.add(Box.createVerticalStrut(2));
        info.add(meta);
        info.add(Box.createVerticalStrut(2));
        info.add(state);

        JButton viewButton = UiHelper.primaryButton("VIEW");
        viewButton.setPreferredSize(new Dimension(86, 30));
        viewButton.addActionListener(e -> app.showCertificate(applicant, application));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(viewButton);
        if (due) {
            JButton renewButton = UiHelper.secondaryButton("RENEW");
            renewButton.setPreferredSize(new Dimension(96, 30));
            renewButton.addActionListener(e -> app.showRenewal(applicant, application));
            actions.add(renewButton);
        }

        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.add(info, BorderLayout.CENTER);
        row.add(actions, BorderLayout.EAST);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xC8C8C8)),
                BorderFactory.createEmptyBorder(4, 0, 8, 0)));
        UiHelper.limitHeight(row);
        return row;
    }
}
