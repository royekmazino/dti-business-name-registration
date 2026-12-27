package com.dti.registration.ui.staff;

import com.dti.registration.model.Application;
import com.dti.registration.model.ApplicationStatus;
import com.dti.registration.model.DTIStaff;
import com.dti.registration.ui.MainApp;
import com.dti.registration.ui.components.UiHelper;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * DTI staff application list in the classic Swing split layout: filters and
 * table on the left, Review Application panel on the right.
 */
public class StaffApplicationsView extends JPanel {

    private final MainApp app;
    private final DTIStaff staff;
    private final List<Application> displayed = new ArrayList<>();
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[]{"All", "Pending", "Approved", "Rejected"});
    private final JTextField searchField = UiHelper.textField("Search applications...");
    private final JLabel countsLabel = new JLabel(" ");
    private final JPanel reviewHost = new JPanel(new BorderLayout());

    private String selectedApplicationId;
    private boolean updating;

    public StaffApplicationsView(MainApp app, DTIStaff staff) {
        this(app, staff, null);
    }

    public StaffApplicationsView(MainApp app, DTIStaff staff, String focusApplicationId) {
        this.app = app;
        this.staff = staff;
        this.selectedApplicationId = focusApplicationId;

        setLayout(new BorderLayout(0, 12));
        setBackground(UiHelper.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 16, 16));

        tableModel = new DefaultTableModel(
                new Object[]{"Submitted", "Applicant", "Proposed Names", "Scope", "Payment", "Status"}, 0) {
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
                    selectedApplicationId = selected.getApplicationId();
                    showReview(selected);
                }
            }
        });

        add(buildHeader(), BorderLayout.NORTH);

        reviewHost.setOpaque(false);
        JPanel reviewWrap = new JPanel(new BorderLayout());
        reviewWrap.setOpaque(false);
        reviewWrap.setPreferredSize(new Dimension(376, 400));
        reviewWrap.add(reviewHost, BorderLayout.NORTH);

        JPanel mainCols = new JPanel(new BorderLayout(12, 0));
        mainCols.setOpaque(false);
        mainCols.add(UiHelper.tablePanel(table), BorderLayout.CENTER);
        mainCols.add(reviewWrap, BorderLayout.EAST);
        add(mainCols, BorderLayout.CENTER);

        statusFilter.setFont(UiHelper.baseFont());
        statusFilter.setPreferredSize(new Dimension(110, 28));
        statusFilter.addActionListener(e -> refreshTable());
        UiHelper.onTextChange(searchField, this::refreshTable);
        refreshTable();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        JLabel title = new JLabel("APPLICATIONS");
        title.setFont(UiHelper.boldFont(20f));
        title.setForeground(UiHelper.TEXT);
        countsLabel.setFont(UiHelper.baseFont().deriveFont(11f));
        countsLabel.setForeground(UiHelper.MUTED);
        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);
        titleBox.add(title);
        titleBox.add(Box.createVerticalStrut(3));
        titleBox.add(countsLabel);
        header.add(titleBox, BorderLayout.WEST);

        searchField.setPreferredSize(new Dimension(180, 28));
        JButton refreshButton = UiHelper.secondaryButton("REFRESH");
        refreshButton.setPreferredSize(new Dimension(92, 30));
        refreshButton.addActionListener(e -> refreshTable());

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        toolbar.setOpaque(false);
        toolbar.add(toolbarLabel("Status:"));
        toolbar.add(statusFilter);
        toolbar.add(toolbarLabel("Search:"));
        toolbar.add(searchField);
        toolbar.add(refreshButton);
        header.add(toolbar, BorderLayout.EAST);
        return header;
    }

    private static JLabel toolbarLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiHelper.baseFont());
        return label;
    }

    private void configureColumns() {
        int[] widths = {86, 160, 200, 120, 62, 72};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    private void refreshTable() {
        String filter = String.valueOf(statusFilter.getSelectedItem());
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);

        List<Application> all = app.getReviewService().getAllApplications();
        long pendingCount = all.stream().filter(a -> a.getStatus() == ApplicationStatus.PENDING).count();
        long pendingUnpaid = all.stream()
                .filter(a -> a.getStatus() == ApplicationStatus.PENDING && !a.isPaid()).count();
        countsLabel.setText(all.size() + " total  \u00b7  " + pendingCount + " pending"
                + (pendingUnpaid > 0 ? "  \u00b7  " + pendingUnpaid + " unpaid" : ""));

        updating = true;
        tableModel.setRowCount(0);
        displayed.clear();
        for (Application application : all) {
            if (!"All".equals(filter) && !application.getStatus().getDisplayName().equals(filter)) {
                continue;
            }
            if (!query.isBlank() && !matchesSearch(application, query)) {
                continue;
            }
            displayed.add(application);
            tableModel.addRow(new Object[]{
                    String.valueOf(application.getDateSubmitted()),
                    application.getApplicant().getFullName() + " (" + application.getApplicant().getUsername() + ")",
                    application.getBusiness().getRegisteredBusinessName() != null
                            ? application.getBusiness().getRegisteredBusinessName()
                            : String.join(" / ", application.getProposedNames()),
                    application.getBusiness().getTerritorialScope().getDisplayName(),
                    application.isPaid() ? "Paid" : "Unpaid",
                    application.getStatus().getDisplayName()
            });
        }

        if (displayed.isEmpty()) {
            updating = false;
            showReview(null);
            return;
        }

        int index = 0;
        if (selectedApplicationId != null) {
            for (int i = 0; i < displayed.size(); i++) {
                if (displayed.get(i).getApplicationId().equals(selectedApplicationId)) {
                    index = i;
                    break;
                }
            }
        }
        table.getSelectionModel().setSelectionInterval(index, index);
        table.scrollRectToVisible(table.getCellRect(index, 0, true));
        updating = false;
        selectedApplicationId = displayed.get(index).getApplicationId();
        showReview(displayed.get(index));
    }

    private static boolean matchesSearch(Application application, String searchLower) {
        if (application.getApplicationId().toLowerCase(Locale.ROOT).contains(searchLower)
                || application.getApplicant().getFullName().toLowerCase(Locale.ROOT).contains(searchLower)
                || application.getApplicant().getUsername().toLowerCase(Locale.ROOT).contains(searchLower)) {
            return true;
        }
        for (String name : application.getProposedNames()) {
            if (name.toLowerCase(Locale.ROOT).contains(searchLower)) {
                return true;
            }
        }
        String registered = application.getBusiness().getRegisteredBusinessName();
        return registered != null && registered.toLowerCase(Locale.ROOT).contains(searchLower);
    }

    private void showReview(Application application) {
        reviewHost.removeAll();
        if (application == null) {
            JLabel empty = new JLabel(displayed.isEmpty()
                    ? "No applications match the current filter."
                    : "Select an application to review.");
            empty.setFont(UiHelper.baseFont());
            empty.setForeground(UiHelper.MUTED);
            empty.setBorder(BorderFactory.createEmptyBorder(12, 10, 12, 10));
            reviewHost.add(empty, BorderLayout.NORTH);
        } else {
            reviewHost.add(new StaffReviewView(app, staff, application, this::refreshTable),
                    BorderLayout.CENTER);
        }
        reviewHost.revalidate();
        reviewHost.repaint();
    }
}
