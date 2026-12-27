package com.dti.registration.ui.applicant;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.ApplicationStatus;
import com.dti.registration.ui.MainApp;
import com.dti.registration.ui.components.StatusBadge;
import com.dti.registration.ui.components.UiHelper;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * "My applications" screen in the classic Swing layout: title + filter/search
 * toolbar, a JTable on the left, and an Application Details form on the right.
 */
public class ApplicationStatusView extends JPanel {

    private final MainApp app;
    private final Applicant applicant;
    private final List<Application> allApplications;
    private final List<Application> displayed = new ArrayList<>();
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[]{"All", "Pending", "Approved", "Rejected"});
    private final JTextField searchField = UiHelper.textField("Search applications...");
    private final JPanel detailsPanel = new JPanel();

    private String focusedApplicationId;
    private boolean updating;

    public ApplicationStatusView(MainApp app, Applicant applicant) {
        this(app, applicant, null);
    }

    public ApplicationStatusView(MainApp app, Applicant applicant, String focusApplicationId) {
        this.app = app;
        this.applicant = applicant;
        this.focusedApplicationId = focusApplicationId;
        this.allApplications = app.getApplicationService().getApplicationsForApplicant(applicant);

        setLayout(new BorderLayout(0, 12));
        setBackground(UiHelper.BG);
        setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 16, 16, 16));

        tableModel = new DefaultTableModel(
                new Object[]{"Application", "Business name", "Scope", "Submitted", "Payment", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        UiHelper.styleTable(table);
        configureColumns();
        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || updating) {
                return;
            }
            int row = table.getSelectedRow();
            if (row >= 0) {
                int modelRow = table.convertRowIndexToModel(row);
                if (modelRow >= 0 && modelRow < displayed.size()) {
                    Application selected = displayed.get(modelRow);
                    focusedApplicationId = selected.getApplicationId();
                    showDetail(selected);
                }
            }
        });

        add(buildHeader(), BorderLayout.NORTH);

        JPanel tablePanel = UiHelper.tablePanel(table);
        detailsPanel.setLayout(new BoxLayout(detailsPanel, BoxLayout.Y_AXIS));
        detailsPanel.setBackground(UiHelper.BG);
        detailsPanel.setBorder(UiHelper.etchedBorder());
        detailsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel detailsWrap = new JPanel(new BorderLayout());
        detailsWrap.setOpaque(false);
        detailsWrap.setPreferredSize(new Dimension(380, 400));
        detailsWrap.add(detailsPanel, BorderLayout.NORTH);

        JPanel mainCols = new JPanel(new BorderLayout(12, 0));
        mainCols.setOpaque(false);
        mainCols.add(tablePanel, BorderLayout.CENTER);
        mainCols.add(detailsWrap, BorderLayout.EAST);
        add(mainCols, BorderLayout.CENTER);

        statusFilter.addActionListener(e -> applyFilter());
        UiHelper.onTextChange(searchField, this::applyFilter);
        applyFilter();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        JLabel title = new JLabel("MY APPLICATIONS");
        title.setFont(UiHelper.boldFont(20f));
        title.setForeground(UiHelper.TEXT);
        header.add(title, BorderLayout.WEST);

        statusFilter.setFont(UiHelper.baseFont());
        statusFilter.setPreferredSize(new Dimension(110, 28));
        searchField.setPreferredSize(new Dimension(180, 28));

        JButton refresh = UiHelper.secondaryButton("REFRESH");
        refresh.setPreferredSize(new Dimension(92, 30));
        refresh.addActionListener(e -> app.showApplicationStatus(applicant, focusedApplicationId));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        toolbar.setOpaque(false);
        toolbar.add(toolbarLabel("Status:"));
        toolbar.add(statusFilter);
        toolbar.add(toolbarLabel("Search:"));
        toolbar.add(searchField);
        toolbar.add(refresh);
        header.add(toolbar, BorderLayout.EAST);
        return header;
    }

    private static JLabel toolbarLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiHelper.baseFont());
        return label;
    }

    private void configureColumns() {
        int[] widths = {96, 250, 122, 86, 64, 72};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    private void applyFilter() {
        Application keep = selectedApplication();
        String keepId = keep != null ? keep.getApplicationId() : focusedApplicationId;

        String filter = String.valueOf(statusFilter.getSelectedItem());
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);

        updating = true;
        tableModel.setRowCount(0);
        displayed.clear();
        for (Application application : allApplications) {
            if (!"All".equals(filter) && !application.getStatus().getDisplayName().equals(filter)) {
                continue;
            }
            if (!query.isBlank() && !matchesSearch(application, query)) {
                continue;
            }
            displayed.add(application);
            tableModel.addRow(new Object[]{
                    application.getApplicationId(),
                    displayName(application),
                    application.getBusiness().getTerritorialScope().getDisplayName(),
                    String.valueOf(application.getDateSubmitted()),
                    application.isPaid() ? "Paid" : "Unpaid",
                    application.getStatus().getDisplayName()
            });
        }

        if (displayed.isEmpty()) {
            updating = false;
            focusedApplicationId = null;
            showPlaceholderDetail(allApplications.isEmpty()
                    ? "No applications yet."
                    : "No applications match the current filter.");
            return;
        }

        int index = 0;
        if (keepId != null) {
            for (int i = 0; i < displayed.size(); i++) {
                if (displayed.get(i).getApplicationId().equals(keepId)) {
                    index = i;
                    break;
                }
            }
        }
        table.getSelectionModel().setSelectionInterval(index, index);
        table.scrollRectToVisible(table.getCellRect(index, 0, true));
        updating = false;
        focusedApplicationId = displayed.get(index).getApplicationId();
        showDetail(displayed.get(index));
    }

    private Application selectedApplication() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(row);
        return modelRow >= 0 && modelRow < displayed.size() ? displayed.get(modelRow) : null;
    }

    private static String displayName(Application application) {
        return application.getBusiness().getRegisteredBusinessName() != null
                ? application.getBusiness().getRegisteredBusinessName()
                : String.join(" / ", application.getProposedNames());
    }

    private static boolean matchesSearch(Application application, String queryLower) {
        if (application.getApplicationId().toLowerCase(Locale.ROOT).contains(queryLower)
                || application.getBusiness().getTerritorialScope().getDisplayName().toLowerCase(Locale.ROOT)
                .contains(queryLower)) {
            return true;
        }
        for (String name : application.getProposedNames()) {
            if (name.toLowerCase(Locale.ROOT).contains(queryLower)) {
                return true;
            }
        }
        String registered = application.getBusiness().getRegisteredBusinessName();
        return registered != null && registered.toLowerCase(Locale.ROOT).contains(queryLower);
    }

    private void showPlaceholderDetail(String message) {
        detailsPanel.removeAll();
        JLabel title = UiHelper.cardTitle("Application Details");
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel msg = new JLabel(message);
        msg.setFont(UiHelper.baseFont());
        msg.setForeground(UiHelper.MUTED);
        msg.setAlignmentX(Component.LEFT_ALIGNMENT);
        detailsPanel.add(title);
        detailsPanel.add(Box.createVerticalStrut(8));
        detailsPanel.add(msg);
        detailsPanel.revalidate();
        detailsPanel.repaint();
    }

    private void showDetail(Application application) {
        detailsPanel.removeAll();

        JLabel title = UiHelper.cardTitle("Application Details");
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        detailsPanel.add(title);
        detailsPanel.add(Box.createVerticalStrut(10));

        JPanel heading = new JPanel(new BorderLayout(8, 0));
        heading.setOpaque(false);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        JLabel names = new JLabel("<html><body style='width:220px'><b>"
                + UiHelper.escapeHtml(String.join(" \u00b7 ", application.getProposedNames()))
                + "</b></body></html>");
        names.setFont(UiHelper.boldFont());
        names.setForeground(UiHelper.TEXT);
        JLabel state = new StatusBadge(application.getStatus());
        state.setVerticalAlignment(SwingConstants.TOP);
        state.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 4, 0, 0));
        heading.add(names, BorderLayout.CENTER);
        heading.add(state, BorderLayout.EAST);
        detailsPanel.add(heading);
        detailsPanel.add(Box.createVerticalStrut(8));

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setAlignmentX(Component.LEFT_ALIGNMENT);
        int row = 0;
        row = addDetailRow(form, row, "Submitted", String.valueOf(application.getDateSubmitted()), false);
        row = addDetailRow(form, row, "Business",
                application.getBusiness().getBusinessTypeLabel() + " \u00b7 "
                        + application.getBusiness().getBusinessAddress(), false);
        row = addDetailRow(form, row, "Activity", application.getBusiness().getBusinessActivity(), false);
        row = addDetailRow(form, row, "Scope",
                application.getBusiness().getTerritorialScope().getDisplayName() + " \u00b7 "
                        + UiHelper.money(application.getBusiness().getTerritorialScope().getFee())
                        + " + PHP 30.00 stamp", false);
        if (application.getInitialPayment() != null) {
            row = addDetailRow(form, row, "Payment",
                    UiHelper.money(application.getInitialPayment().computeTotal())
                            + " \u00b7 " + application.getInitialPayment().getMethod().getDisplayName()
                            + " \u00b7 " + application.getInitialPayment().getPaymentDate()
                            + " \u00b7 Ref " + application.getInitialPayment().getReferenceNo(), false);
        } else {
            row = addDetailRow(form, row, "Payment", "Not paid", false);
        }
        if (application.getReviewer() != null) {
            row = addDetailRow(form, row, "Reviewed",
                    application.getReviewer().getUsername() + " \u00b7 " + application.getDateDecided(), false);
        }
        if (application.getCurrentCertificate() != null) {
            row = addDetailRow(form, row, "Certificate",
                    application.getCurrentCertificate().getCertificateNo() + " \u00b7 valid until "
                            + application.getCurrentCertificate().getExpiryDate()
                            + (application.getCurrentCertificate().isExpiredOn(LocalDate.now()) ? " (expired)" : ""), false);
        }
        if (application.getStatus() == ApplicationStatus.REJECTED) {
            addDetailRow(form, row, "Rejection reason", application.getRejectionReason(), true);
        }
        detailsPanel.add(form);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (application.getStatus() == ApplicationStatus.PENDING && !application.isPaid()) {
            JButton pay = UiHelper.primaryButton("PAY NOW");
            pay.setPreferredSize(new Dimension(110, 30));
            pay.addActionListener(e -> app.showPayment(applicant, application));
            actions.add(pay);
        }
        if (application.getStatus() == ApplicationStatus.APPROVED && application.getCurrentCertificate() != null) {
            JButton viewCert = UiHelper.primaryButton("VIEW CERTIFICATE");
            viewCert.setPreferredSize(new Dimension(160, 30));
            viewCert.addActionListener(e -> app.showCertificate(applicant, application));
            actions.add(viewCert);
            if (application.getCurrentCertificate().isDueForRenewalOn(LocalDate.now())) {
                JButton renew = UiHelper.secondaryButton("RENEW REGISTRATION");
                renew.setPreferredSize(new Dimension(170, 30));
                renew.addActionListener(e -> app.showRenewal(applicant, application));
                actions.add(renew);
            }
        }
        if (actions.getComponentCount() > 0) {
            detailsPanel.add(Box.createVerticalStrut(6));
            detailsPanel.add(actions);
        }

        detailsPanel.revalidate();
        detailsPanel.repaint();
    }

    private int addDetailRow(JPanel form, int row, String labelText, String value, boolean reject) {
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.gridy = row;
        gc.anchor = GridBagConstraints.NORTHWEST;
        gc.insets = new Insets(0, 0, 6, 8);
        JLabel label = new JLabel(labelText + ":");
        label.setFont(UiHelper.baseFont());
        label.setForeground(UiHelper.TEXT);
        label.setPreferredSize(new Dimension(100, 20));
        form.add(label, gc);

        gc.gridx = 1;
        gc.weightx = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.insets = new Insets(0, 0, 6, 0);
        form.add(UiHelper.readOnlyField(value, reject), gc);
        return row + 1;
    }
}
