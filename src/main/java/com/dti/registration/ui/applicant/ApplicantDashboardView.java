package com.dti.registration.ui.applicant;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.ApplicationStatus;
import com.dti.registration.ui.MainApp;
import com.dti.registration.ui.components.StatusBadge;
import com.dti.registration.ui.components.UiHelper;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.List;

/**
 * Applicant home screen: plain header, four count boxes, recent applications
 * on the left, and quick actions + account summary on the right.
 */
public class ApplicantDashboardView extends JPanel {

    public ApplicantDashboardView(MainApp app, Applicant applicant) {
        setLayout(new BorderLayout(0, 12));
        setBackground(UiHelper.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 16, 16));

        List<Application> applications = app.getApplicationService().getApplicationsForApplicant(applicant);
        long pending = applications.stream().filter(a -> a.getStatus() == ApplicationStatus.PENDING).count();
        long approved = applications.stream().filter(a -> a.getStatus() == ApplicationStatus.APPROVED).count();
        long rejected = applications.stream().filter(a -> a.getStatus() == ApplicationStatus.REJECTED).count();
        long dueOrExpired = applications.stream()
                .filter(a -> a.getCurrentCertificate() != null
                        && a.getCurrentCertificate().isDueForRenewalOn(LocalDate.now()))
                .count();

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);
        top.add(UiHelper.pageHeader("Welcome, " + applicant.getFullName(),
                "Manage your business name registrations."));
        top.add(Box.createVerticalStrut(10));
        top.add(statsRow(applications.size(), pending, approved, rejected));
        add(top, BorderLayout.NORTH);

        JPanel columns = new JPanel(new BorderLayout(12, 0));
        columns.setOpaque(false);
        columns.add(recentApplicationsCard(applications), BorderLayout.CENTER);

        JPanel right = new JPanel();
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        right.setOpaque(false);
        right.setPreferredSize(new Dimension(340, 400));
        JPanel actions = actionsCard(app, applicant, dueOrExpired);
        JPanel account = accountCard(applicant);
        UiHelper.limitHeight(actions);
        UiHelper.limitHeight(account);
        right.add(actions);
        right.add(Box.createVerticalStrut(12));
        right.add(account);
        right.add(Box.createVerticalGlue());
        columns.add(right, BorderLayout.EAST);
        add(columns, BorderLayout.CENTER);
    }

    private JPanel statsRow(long total, long pending, long approved, long rejected) {
        JPanel row = new JPanel(new GridLayout(1, 4, 12, 0));
        row.setOpaque(false);
        row.add(statCard("Total", total, UiHelper.ACCENT));
        row.add(statCard("Pending", pending, UiHelper.WARNING));
        row.add(statCard("Approved", approved, UiHelper.SUCCESS));
        row.add(statCard("Rejected", rejected, UiHelper.ERROR));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 78));
        return row;
    }

    private JPanel statCard(String label, long value, Color color) {
        JLabel valueLabel = new JLabel(String.valueOf(value));
        valueLabel.setFont(UiHelper.boldFont(22f));
        valueLabel.setForeground(color);
        valueLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel labelLabel = new JLabel(label);
        labelLabel.setFont(UiHelper.baseFont().deriveFont(11f));
        labelLabel.setForeground(UiHelper.MUTED);
        labelLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(UiHelper.BG);
        card.setBorder(UiHelper.etchedBorder());
        card.add(valueLabel);
        card.add(Box.createVerticalStrut(2));
        card.add(labelLabel);
        return card;
    }

    private JPanel actionsCard(MainApp app, Applicant applicant, long dueOrExpired) {
        JButton newButton = UiHelper.primaryButton("NEW REGISTRATION");
        newButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        newButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        newButton.addActionListener(e -> app.showBusinessTypeSelection(applicant));

        JButton statusButton = UiHelper.secondaryButton("My applications");
        statusButton.addActionListener(e -> app.showApplicationStatus(applicant));
        JButton certButton = UiHelper.secondaryButton("My certificates");
        certButton.addActionListener(e -> app.showCertificates(applicant));

        JPanel secondary = new JPanel(new GridLayout(1, 2, 8, 0));
        secondary.setOpaque(false);
        secondary.setAlignmentX(Component.LEFT_ALIGNMENT);
        secondary.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        secondary.add(statusButton);
        secondary.add(certButton);

        JPanel card = UiHelper.card(UiHelper.cardTitle("Quick actions"), newButton, secondary);
        if (dueOrExpired > 0) {
            JLabel dueNote = new JLabel(dueOrExpired + " certificate(s) due for renewal");
            dueNote.setFont(UiHelper.boldFont());
            dueNote.setForeground(UiHelper.ERROR);
            card.add(Box.createVerticalStrut(8));
            card.add(dueNote);
        }
        return card;
    }

    private JPanel recentApplicationsCard(List<Application> applications) {
        JPanel card = UiHelper.card(UiHelper.cardTitle("Recent applications"));
        if (applications.isEmpty()) {
            JLabel empty = new JLabel("No applications yet.");
            empty.setFont(UiHelper.baseFont());
            empty.setForeground(UiHelper.MUTED);
            card.add(Box.createVerticalStrut(8));
            card.add(empty);
            return card;
        }
        int count = 0;
        for (Application application : applications) {
            if (count++ >= 4) {
                break;
            }
            JLabel names = new JLabel(String.join(" \u00b7 ", application.getProposedNames()));
            names.setFont(UiHelper.baseFont());
            names.setForeground(UiHelper.TEXT);
            JLabel meta = new JLabel(application.getDateSubmitted()
                    + "  \u00b7  " + application.getBusiness().getTerritorialScope().getDisplayName()
                    + "  \u00b7  " + (application.isPaid() ? "Paid" : "Unpaid"));
            meta.setFont(UiHelper.baseFont().deriveFont(11f));
            meta.setForeground(UiHelper.MUTED);

            JPanel info = new JPanel();
            info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
            info.setOpaque(false);
            info.add(names);
            info.add(Box.createVerticalStrut(2));
            info.add(meta);

            JPanel row = new JPanel(new BorderLayout(12, 0));
            row.setOpaque(false);
            row.add(info, BorderLayout.CENTER);
            row.add(new StatusBadge(application.getStatus()), BorderLayout.EAST);
            row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xC8C8C8)),
                    BorderFactory.createEmptyBorder(6, 0, 6, 0)));
            UiHelper.limitHeight(row);
            UiHelper.addRow(card, Box.createVerticalStrut(2));
            UiHelper.addRow(card, row);
        }
        return card;
    }

    private JPanel accountCard(Applicant applicant) {
        return UiHelper.card(
                UiHelper.cardTitle("Account"),
                UiHelper.detailRow("Username", applicant.getUsername()),
                UiHelper.detailRow("Birth date", applicant.getBirthDate()
                        + " (" + applicant.getAgeOn(LocalDate.now()) + ")"),
                UiHelper.detailRow("Citizenship", applicant.getCitizenship()),
                UiHelper.detailRow("TIN", applicant.getTin()),
                UiHelper.detailRow("Address", applicant.getResidentialAddress()));
    }
}
