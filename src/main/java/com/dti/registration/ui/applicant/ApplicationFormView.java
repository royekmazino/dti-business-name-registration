package com.dti.registration.ui.applicant;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.Business;
import com.dti.registration.service.ValidationException;
import com.dti.registration.ui.MainApp;
import com.dti.registration.ui.components.StepIndicator;
import com.dti.registration.ui.components.UiHelper;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Step 2 of the registration wizard: confirm owner/business details and
 * propose up to 3 business names.
 */
public class ApplicationFormView extends JPanel {

    public ApplicationFormView(MainApp app, Applicant applicant, Business business) {
        setLayout(new BorderLayout(0, 12));
        setBackground(UiHelper.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 16, 16));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);
        top.add(UiHelper.pageHeader("Propose business names", "Up to three names; DTI staff approves one."));
        top.add(Box.createVerticalStrut(2));
        top.add(StepIndicator.forRegistration(1));
        add(top, BorderLayout.NORTH);

        JTextField name1 = UiHelper.textField("First choice (required)");
        JTextField name2 = UiHelper.textField("Second choice (optional)");
        JTextField name3 = UiHelper.textField("Third choice (optional)");
        for (JTextField field : List.of(name1, name2, name3)) {
            field.setPreferredSize(new Dimension(300, 28));
        }

        JLabel liveHint = new JLabel(" ");
        liveHint.setFont(UiHelper.baseFont());
        liveHint.setForeground(UiHelper.MUTED);
        liveHint.setAlignmentX(Component.LEFT_ALIGNMENT);

        for (JTextField field : List.of(name1, name2, name3)) {
            UiHelper.onTextChange(field, () -> {
                String text = field.getText() == null ? "" : field.getText().trim();
                if (text.isEmpty()) {
                    liveHint.setText(" ");
                    liveHint.setForeground(UiHelper.MUTED);
                } else if (app.getApplicationService().isNameAlreadyRegistered(text, null)) {
                    liveHint.setText("'" + text + "' is already registered.");
                    liveHint.setForeground(UiHelper.ERROR);
                } else {
                    liveHint.setText("'" + text + "' looks available.");
                    liveHint.setForeground(UiHelper.SUCCESS);
                }
            });
        }

        JButton submitButton = UiHelper.primaryButton("SUBMIT APPLICATION");
        submitButton.setPreferredSize(new Dimension(180, 30));
        submitButton.addActionListener(e ->
                handleSubmit(app, applicant, business, List.of(name1, name2, name3)));

        JButton backButton = UiHelper.secondaryButton("BACK");
        backButton.setPreferredSize(new Dimension(90, 30));
        backButton.addActionListener(e -> app.showBusinessTypeSelection(applicant));

        JPanel buttonRow = new JPanel(new BorderLayout());
        buttonRow.setOpaque(false);
        buttonRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttonRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        buttonRow.add(backButton, BorderLayout.WEST);
        buttonRow.add(submitButton, BorderLayout.EAST);

        JPanel ownerCard = UiHelper.card(
                UiHelper.cardTitle("Business owner"),
                UiHelper.detailRow("Name", applicant.getFullName()),
                UiHelper.detailRow("Birth date", applicant.getBirthDate()
                        + " (" + applicant.getAgeOn(LocalDate.now()) + ")"),
                UiHelper.detailRow("Citizenship", applicant.getCitizenship()),
                UiHelper.detailRow("TIN", applicant.getTin()),
                UiHelper.detailRow("Address", applicant.getResidentialAddress()));

        JPanel businessCard = UiHelper.card(
                UiHelper.cardTitle("Business"),
                UiHelper.detailRow("Type", business.getBusinessTypeLabel()),
                UiHelper.detailRow("Scope", business.getTerritorialScope().getDisplayName()
                        + " \u00b7 " + UiHelper.money(business.getTerritorialScope().getFee())),
                UiHelper.detailRow("Address", business.getBusinessAddress()),
                UiHelper.detailRow("Activity", business.getBusinessActivity()));

        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setOpaque(false);
        UiHelper.limitHeight(ownerCard);
        UiHelper.limitHeight(businessCard);
        left.add(ownerCard);
        left.add(Box.createVerticalStrut(12));
        left.add(businessCard);
        left.add(Box.createVerticalGlue());

        JPanel namesCard = UiHelper.card(
                UiHelper.cardTitle("Proposed names"),
                UiHelper.labelledField("1st choice", name1),
                UiHelper.labelledField("2nd choice", name2),
                UiHelper.labelledField("3rd choice", name3),
                liveHint,
                buttonRow);
        namesCard.setPreferredSize(new Dimension(430, 400));

        JPanel columns = new JPanel(new BorderLayout(12, 0));
        columns.setOpaque(false);
        columns.add(left, BorderLayout.CENTER);
        columns.add(namesCard, BorderLayout.EAST);
        add(columns, BorderLayout.CENTER);
    }

    private void handleSubmit(MainApp app, Applicant applicant, Business business, List<JTextField> nameFields) {
        List<String> names = new ArrayList<>();
        for (JTextField field : nameFields) {
            if (field.getText() != null && !field.getText().isBlank()) {
                names.add(field.getText().trim());
            }
        }
        if (names.isEmpty()) {
            UiHelper.showError("Business name required", "Enter at least one proposed business name.");
            return;
        }
        String summary = "Submit this application?\n\n"
                + "Names: " + String.join(", ", names) + "\n"
                + "Scope: " + business.getTerritorialScope().getDisplayName()
                + " (" + UiHelper.money(business.getTerritorialScope().getFee()) + " + PHP 30.00 stamp tax)\n\n"
                + "You will pay next, then DTI staff will review it.";
        if (!UiHelper.confirm("Confirm submission", summary)) {
            return;
        }
        try {
            Application application = app.getApplicationService().submitApplication(applicant, business, names);
            UiHelper.showInfo("Application submitted",
                    "Application " + application.getApplicationId() + " has been submitted.\n"
                            + "Please pay the registration fee next.");
            app.showPayment(applicant, application);
        } catch (ValidationException | IllegalArgumentException ex) {
            UiHelper.showError("Cannot submit application", ex.getMessage());
        }
    }
}
