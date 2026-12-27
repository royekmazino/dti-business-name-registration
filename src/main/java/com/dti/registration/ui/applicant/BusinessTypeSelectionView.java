package com.dti.registration.ui.applicant;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Business;
import com.dti.registration.model.Cooperative;
import com.dti.registration.model.Corporation;
import com.dti.registration.model.Partnership;
import com.dti.registration.model.RegisteringAgency;
import com.dti.registration.model.SoleProprietorship;
import com.dti.registration.model.TerritorialScope;
import com.dti.registration.ui.MainApp;
import com.dti.registration.ui.components.StepIndicator;
import com.dti.registration.ui.components.UiHelper;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;

/**
 * Step 1 of the registration wizard: choose the business type and enter
 * business details. The agency is decided polymorphically by the chosen
 * {@link Business} object; non-DTI types are redirected to the SEC/CDA.
 */
public class BusinessTypeSelectionView extends JPanel {

    private enum Kind {SOLE_PROPRIETORSHIP, PARTNERSHIP, CORPORATION, COOPERATIVE}

    private final ButtonGroup typeGroup = new ButtonGroup();
    private final JTextField addressField = UiHelper.textField("Business address");
    private final JTextField activityField = UiHelper.textField("e.g. Retail of sari-sari goods");
    private final JComboBox<TerritorialScope> scopeCombo = new JComboBox<>(TerritorialScope.values());
    private final JLabel agencyPanel = new JLabel();

    public BusinessTypeSelectionView(MainApp app, Applicant applicant) {
        setLayout(new BorderLayout(0, 12));
        setBackground(UiHelper.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 16, 16));

        scopeCombo.setFont(UiHelper.baseFont());
        scopeCombo.setPreferredSize(new Dimension(300, 28));
        addressField.setPreferredSize(new Dimension(300, 28));
        activityField.setPreferredSize(new Dimension(300, 28));
        scopeCombo.setSelectedIndex(-1);

        agencyPanel.setFont(UiHelper.boldFont());
        agencyPanel.setOpaque(false);
        agencyPanel.setVisible(false);
        agencyPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        agencyPanel.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);
        top.add(UiHelper.pageHeader("New registration", "Sole proprietorships only."));
        top.add(Box.createVerticalStrut(2));
        top.add(StepIndicator.forRegistration(0));
        add(top, BorderLayout.NORTH);

        JPanel typeCard = UiHelper.card(UiHelper.cardTitle("Business type"));
        addTypeOption(typeCard, Kind.SOLE_PROPRIETORSHIP, "Sole Proprietorship", "One owner \u00b7 registers with DTI");
        addTypeOption(typeCard, Kind.PARTNERSHIP, "Partnership", "Two or more owners \u00b7 registers with SEC");
        addTypeOption(typeCard, Kind.CORPORATION, "Corporation", "Separate legal personality \u00b7 registers with SEC");
        addTypeOption(typeCard, Kind.COOPERATIVE, "Cooperative", "Owned by members \u00b7 registers with CDA");

        JButton continueButton = UiHelper.primaryButton("Continue");
        continueButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        continueButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        continueButton.addActionListener(e -> handleContinue(app, applicant));

        JPanel detailsCard = UiHelper.card(
                UiHelper.cardTitle("Business details"),
                UiHelper.labelledField("Business address", addressField),
                UiHelper.labelledField("Business activity", activityField),
                UiHelper.labelledField("Territorial scope", scopeCombo),
                agencyPanel,
                continueButton);
        detailsCard.setPreferredSize(new Dimension(430, 400));

        JPanel columns = new JPanel(new BorderLayout(12, 0));
        columns.setOpaque(false);
        columns.add(typeCard, BorderLayout.CENTER);
        columns.add(detailsCard, BorderLayout.EAST);
        add(columns, BorderLayout.CENTER);

        UiHelper.onTextChange(addressField, () -> updateAgencyPanel());
        UiHelper.onTextChange(activityField, () -> updateAgencyPanel());
        scopeCombo.addActionListener(e -> updateAgencyPanel());
        updateAgencyPanel();
    }

    private void addTypeOption(JPanel typeCard, Kind kind, String name, String description) {
        JRadioButton radio = new JRadioButton(name);
        radio.setActionCommand(kind.name());
        radio.setFont(UiHelper.baseFont());
        radio.setOpaque(false);
        radio.setAlignmentX(Component.LEFT_ALIGNMENT);
        radio.addActionListener(e -> updateAgencyPanel());
        typeGroup.add(radio);

        JLabel desc = new JLabel(description);
        desc.setFont(UiHelper.baseFont().deriveFont(11f));
        desc.setForeground(UiHelper.MUTED);
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);
        desc.setBorder(BorderFactory.createEmptyBorder(0, 24, 0, 0));

        JPanel option = new JPanel();
        option.setLayout(new BoxLayout(option, BoxLayout.Y_AXIS));
        option.setBackground(new Color(0xF7F7F7));
        option.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xC0C0C0)),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        option.add(radio);
        option.add(desc);
        option.setAlignmentX(Component.LEFT_ALIGNMENT);
        option.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));

        typeCard.add(Box.createVerticalStrut(8));
        UiHelper.addRow(typeCard, option);
    }

    private Kind selectedKind() {
        if (typeGroup.getSelection() == null) {
            return null;
        }
        return Kind.valueOf(typeGroup.getSelection().getActionCommand());
    }

    private Business buildBusinessOrNull() {
        Kind kind = selectedKind();
        TerritorialScope scope = (TerritorialScope) scopeCombo.getSelectedItem();
        if (kind == null || scope == null
                || addressField.getText() == null || addressField.getText().isBlank()
                || activityField.getText() == null || activityField.getText().isBlank()) {
            return null;
        }
        String address = addressField.getText().trim();
        String activity = activityField.getText().trim();
        return switch (kind) {
            case SOLE_PROPRIETORSHIP -> new SoleProprietorship(address, activity, scope);
            case PARTNERSHIP -> new Partnership(address, activity, scope);
            case CORPORATION -> new Corporation(address, activity, scope);
            case COOPERATIVE -> new Cooperative(address, activity, scope);
        };
    }

    private void updateAgencyPanel() {
        Business business = buildBusinessOrNull();
        boolean show = business != null;
        agencyPanel.setVisible(show);
        if (show) {
            RegisteringAgency agency = business.getRegisteringAgency();
            if (agency.isDTI()) {
                agencyPanel.setText("DTI registration \u00b7 Fee "
                        + UiHelper.money(business.getTerritorialScope().getFee()));
                agencyPanel.setForeground(UiHelper.SUCCESS);
            } else {
                agencyPanel.setText(business.getBusinessTypeLabel() + " registers with the "
                        + agency.getCode() + ", not the DTI.");
                agencyPanel.setForeground(UiHelper.WARNING);
            }
        }
        if (agencyPanel.getParent() != null) {
            agencyPanel.getParent().revalidate();
            agencyPanel.getParent().repaint();
        }
    }

    private void handleContinue(MainApp app, Applicant applicant) {
        Business business = buildBusinessOrNull();
        if (business == null) {
            UiHelper.showError("Incomplete details",
                    "Please choose a business type and complete the business details.");
            return;
        }
        RegisteringAgency agency = business.getRegisteringAgency();
        if (!agency.isDTI()) {
            UiHelper.showInfo("Register with the " + agency.getCode(),
                    "A " + business.getBusinessTypeLabel() + " is registered with the "
                            + agency.getCode() + " (" + agency.getFullName() + "), not the DTI.");
            return;
        }
        app.showApplicationForm(applicant, business);
    }
}
