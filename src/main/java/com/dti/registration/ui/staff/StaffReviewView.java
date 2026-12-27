package com.dti.registration.ui.staff;

import com.dti.registration.model.Application;
import com.dti.registration.model.ApplicationStatus;
import com.dti.registration.model.DTIStaff;
import com.dti.registration.model.Payment;
import com.dti.registration.service.ValidationException;
import com.dti.registration.ui.MainApp;
import com.dti.registration.ui.components.StatusBadge;
import com.dti.registration.ui.components.UiHelper;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JSeparator;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;

/**
 * Review panel shown beside the staff applications table. Pending paid
 * applications get Approve/Reject controls; decided ones show the decision.
 */
public class StaffReviewView extends JPanel {

    public StaffReviewView(MainApp app, DTIStaff staff, Application application, Runnable onChanged) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(UiHelper.BG);
        setBorder(UiHelper.etchedBorder());
        setAlignmentX(Component.LEFT_ALIGNMENT);

        boolean pending = application.getStatus() == ApplicationStatus.PENDING;
        boolean paid = application.isPaid();

        JLabel title = UiHelper.cardTitle("Review Application");
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(title);
        add(Box.createVerticalStrut(10));

        JPanel heading = new JPanel(new BorderLayout(8, 0));
        heading.setOpaque(false);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel names = new JLabel("<html><body style='width:220px'><b>"
                + UiHelper.escapeHtml(String.join(" \u00b7 ", application.getProposedNames()))
                + "</b></body></html>");
        names.setFont(UiHelper.boldFont());
        names.setForeground(UiHelper.TEXT);
        JLabel state = new StatusBadge(application.getStatus());
        state.setVerticalAlignment(SwingConstants.TOP);
        state.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 0));
        heading.add(names, BorderLayout.CENTER);
        heading.add(state, BorderLayout.EAST);
        heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        add(heading);
        add(Box.createVerticalStrut(8));

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setAlignmentX(Component.LEFT_ALIGNMENT);
        int row = 0;
        row = addField(form, row, "Applicant",
                application.getApplicant().getFullName() + " (" + application.getApplicant().getUsername() + ")");
        row = addField(form, row, "Business",
                application.getBusiness().getBusinessTypeLabel() + " \u00b7 "
                        + application.getBusiness().getBusinessAddress());
        row = addField(form, row, "Activity", application.getBusiness().getBusinessActivity());
        row = addField(form, row, "Scope",
                application.getBusiness().getTerritorialScope().getDisplayName() + " \u00b7 "
                        + UiHelper.money(application.getBusiness().getTerritorialScope().getFee()));
        addField(form, row, "Payment", paymentText(application));
        add(form);

        add(Box.createVerticalStrut(8));
        JSeparator separator = new JSeparator();
        separator.setAlignmentX(Component.LEFT_ALIGNMENT);
        separator.setMaximumSize(new Dimension(Integer.MAX_VALUE, 2));
        add(separator);
        add(Box.createVerticalStrut(8));

        if (pending) {
            addDecisionControls(app, staff, application, paid, onChanged);
        } else {
            addDecidedSummary(application);
        }
    }

    private void addDecisionControls(MainApp app, DTIStaff staff, Application application,
                                     boolean paid, Runnable onChanged) {
        JLabel section = UiHelper.cardTitle("Decision");
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(section);
        add(Box.createVerticalStrut(6));

        JLabel approveLabel = new JLabel("Approve a name:");
        approveLabel.setFont(UiHelper.baseFont());
        approveLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(approveLabel);

        ButtonGroup nameGroup = new ButtonGroup();
        for (String name : application.getProposedNames()) {
            JRadioButton radio = new JRadioButton(name);
            radio.setFont(UiHelper.baseFont());
            radio.setOpaque(false);
            radio.setActionCommand(name);
            radio.setAlignmentX(Component.LEFT_ALIGNMENT);
            nameGroup.add(radio);
            add(radio);
            if (nameGroup.getSelection() == null) {
                radio.setSelected(true);
            }
        }

        add(Box.createVerticalStrut(6));
        JLabel rejectLabel = new JLabel("Or reject with a reason:");
        rejectLabel.setFont(UiHelper.baseFont());
        rejectLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(rejectLabel);
        add(Box.createVerticalStrut(4));

        JTextArea reasonArea = UiHelper.textArea("Reason (required, shown to the applicant)");
        reasonArea.setAlignmentX(Component.LEFT_ALIGNMENT);
        reasonArea.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        add(reasonArea);

        if (!paid) {
            add(Box.createVerticalStrut(6));
            JLabel disabledNote = new JLabel("Approve / Reject are disabled until the applicant has paid.");
            disabledNote.setFont(UiHelper.baseFont().deriveFont(11f));
            disabledNote.setForeground(UiHelper.WARNING);
            disabledNote.setAlignmentX(Component.LEFT_ALIGNMENT);
            add(disabledNote);
        }

        add(Box.createVerticalStrut(10));
        JButton approveButton = UiHelper.primaryButton("APPROVE APPLICATION");
        approveButton.setEnabled(paid);
        JButton rejectButton = UiHelper.dangerButton("REJECT APPLICATION");
        rejectButton.setEnabled(paid);

        approveButton.addActionListener(e -> {
            if (nameGroup.getSelection() == null) {
                UiHelper.showError("No name selected", "Choose a proposed name to approve.");
                return;
            }
            String chosenName = nameGroup.getSelection().getActionCommand();
            if (!UiHelper.confirm("Approve application",
                    "Approve the business name '" + chosenName + "' for "
                            + application.getApplicant().getFullName() + "?\n\n"
                            + "This issues a certificate valid for 5 years and cannot be undone.")) {
                return;
            }
            try {
                app.getReviewService().approve(application, staff, chosenName);
                UiHelper.showInfo("Application approved",
                        "The certificate for '" + chosenName + "' has been issued.");
                if (onChanged != null) {
                    onChanged.run();
                } else {
                    app.showStaffApplications(staff);
                }
            } catch (ValidationException | IllegalArgumentException ex) {
                UiHelper.showError("Cannot approve", ex.getMessage());
            }
        });

        rejectButton.addActionListener(e -> {
            String reason = reasonArea.getText() == null ? "" : reasonArea.getText().trim();
            if (reason.isBlank()) {
                UiHelper.showError("Reason required", "Please enter a reason for rejecting this application.");
                return;
            }
            if (!UiHelper.confirm("Reject application",
                    "Reject this application?\nReason: " + reason + "\n\nThis cannot be undone.")) {
                return;
            }
            try {
                app.getReviewService().reject(application, staff, reason);
                UiHelper.showInfo("Application rejected",
                        "The applicant will see your reason in their application status.");
                if (onChanged != null) {
                    onChanged.run();
                } else {
                    app.showStaffApplications(staff);
                }
            } catch (ValidationException | IllegalArgumentException ex) {
                UiHelper.showError("Cannot reject", ex.getMessage());
            }
        });

        JPanel actions = new JPanel(new GridLayout(1, 2, 8, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        actions.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        actions.add(approveButton);
        actions.add(rejectButton);
        add(actions);
    }

    private void addDecidedSummary(Application application) {
        JLabel section = UiHelper.cardTitle("Decision");
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(section);
        add(Box.createVerticalStrut(6));

        if (application.getReviewer() != null) {
            UiHelper.addRow(this, UiHelper.detailRow("Decided by",
                    application.getReviewer().getUsername() + " \u00b7 " + application.getDateDecided()));
            add(Box.createVerticalStrut(4));
        }
        if (application.getStatus() == ApplicationStatus.REJECTED) {
            UiHelper.addRow(this, UiHelper.detailRow("Reason", application.getRejectionReason()));
            add(Box.createVerticalStrut(4));
        }
        if (application.getCurrentCertificate() != null) {
            UiHelper.addRow(this, UiHelper.detailRow("Certificate",
                    application.getCurrentCertificate().getCertificateNo()
                            + " \u00b7 valid until " + application.getCurrentCertificate().getExpiryDate()));
        }
    }

    private static String paymentText(Application application) {
        if (application.getInitialPayment() == null) {
            return "Not paid \u2014 cannot be decided yet.";
        }
        Payment payment = application.getInitialPayment();
        return UiHelper.money(payment.computeTotal()) + " \u00b7 " + payment.getMethod().getDisplayName()
                + " \u00b7 " + payment.getPaymentDate() + " \u00b7 Ref " + payment.getReferenceNo();
    }

    private static int addField(JPanel form, int row, String labelText, String value) {
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.gridy = row;
        gc.anchor = GridBagConstraints.NORTHWEST;
        gc.insets = new Insets(0, 0, 6, 8);
        JLabel label = new JLabel(labelText + ":");
        label.setFont(UiHelper.baseFont());
        label.setPreferredSize(new Dimension(100, 20));
        form.add(label, gc);

        gc.gridx = 1;
        gc.weightx = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.insets = new Insets(0, 0, 6, 0);
        form.add(UiHelper.readOnlyField(value), gc);
        return row + 1;
    }
}
