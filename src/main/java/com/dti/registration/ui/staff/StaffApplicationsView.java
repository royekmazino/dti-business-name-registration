package com.dti.registration.ui.staff;

import com.dti.registration.model.Application;
import com.dti.registration.model.ApplicationStatus;
import com.dti.registration.model.DTIStaff;
import com.dti.registration.ui.MainApp;
import com.dti.registration.ui.components.StatusBadge;
import com.dti.registration.ui.components.UiHelper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Locale;

/**
 * DTI staff application list (Phase 6).
 *
 * <p>Filters: status combo (All / Pending / Approved / Rejected) and a live
 * search box (matches applicant name, business names, or application ID).
 * Selecting a row and clicking "Review details" opens the review screen.
 * Unpaid pending applications are visible but cannot be decided yet —
 * the flow is submit → pay → staff review.</p>
 */
public class StaffApplicationsView extends VBox {

    private final MainApp app;
    private final DTIStaff staff;
    private final TableView<Application> table = new TableView<>();
    private final ComboBox<String> statusFilter = new ComboBox<>();
    private final TextField searchField = UiHelper.textField("Search applicant, business name, or application ID...");
    private final Label countsLabel = new Label();

    public StaffApplicationsView(MainApp app, DTIStaff staff) {
        this.app = app;
        this.staff = staff;
        setSpacing(16);
        setPadding(new Insets(24));

        statusFilter.getItems().addAll("All", "Pending", "Approved", "Rejected");
        statusFilter.setValue("All");
        statusFilter.getStyleClass().add("text-input");

        countsLabel.getStyleClass().add("hint-text");

        Button reviewButton = UiHelper.primaryButton("Review details");
        reviewButton.setDisable(true);
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) ->
                reviewButton.setDisable(selected == null));
        reviewButton.setOnAction(e -> {
            Application selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                app.showStaffReview(staff, selected);
            }
        });

        buildColumns();
        refreshTable();

        statusFilter.setOnAction(e -> refreshTable());
        searchField.textProperty().addListener((obs, old, value) -> refreshTable());

        // Refresh re-fetches from the server (network mode), so applications
        // submitted on applicant devices appear without restarting the app.
        Button refreshButton = UiHelper.secondaryButton("Refresh");
        refreshButton.setOnAction(e -> refreshTable());

        HBox filters = new HBox(10, statusFilter, searchField, reviewButton, refreshButton);
        searchField.setPrefWidth(360);

        getChildren().addAll(
                UiHelper.pageHeader("Applications for review",
                        "Logged in as " + staff.getUsername() + " (" + staff.getPosition() + "). "
                                + "Applications awaiting payment cannot be decided yet."),
                countsLabel,
                UiHelper.card(UiHelper.cardTitle("All applications"), filters, table));
    }

    private void buildColumns() {
        table.getStyleClass().add("data-table");

        TableColumn<Application, String> submittedCol = new TableColumn<>("Submitted");
        submittedCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getDateSubmitted())));

        TableColumn<Application, String> applicantCol = new TableColumn<>("Applicant");
        applicantCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getApplicant().getFullName() + " (" + c.getValue().getApplicant().getUsername() + ")"));

        TableColumn<Application, String> namesCol = new TableColumn<>("Proposed names");
        namesCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getBusiness().getRegisteredBusinessName() != null
                        ? c.getValue().getBusiness().getRegisteredBusinessName()
                        : String.join(" / ", c.getValue().getProposedNames())));

        TableColumn<Application, String> scopeCol = new TableColumn<>("Scope");
        scopeCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getBusiness().getTerritorialScope().getDisplayName()));

        TableColumn<Application, String> paymentCol = new TableColumn<>("Payment");
        paymentCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isPaid() ? "Paid" : "Unpaid"));

        TableColumn<Application, ApplicationStatus> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getStatus()));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(ApplicationStatus status, boolean empty) {
                super.updateItem(status, empty);
                setText(null);
                setGraphic(empty || status == null ? null : new StatusBadge(status));
            }
        });

        // Individual adds (not addAll(varargs)) avoid JavaFX's generic-array warning.
        table.getColumns().add(submittedCol);
        table.getColumns().add(applicantCol);
        table.getColumns().add(namesCol);
        table.getColumns().add(scopeCol);
        table.getColumns().add(paymentCol);
        table.getColumns().add(statusCol);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(new Label("No applications match the current filter."));
    }

    private void refreshTable() {
        String filter = statusFilter.getValue() == null ? "All" : statusFilter.getValue();
        String search = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);

        List<Application> all = app.getReviewService().getAllApplications();
        long pendingCount = all.stream().filter(a -> a.getStatus() == ApplicationStatus.PENDING).count();
        long pendingUnpaid = all.stream()
                .filter(a -> a.getStatus() == ApplicationStatus.PENDING && !a.isPaid()).count();
        countsLabel.setText(all.size() + " application(s) total  ·  " + pendingCount
                + " pending" + (pendingUnpaid > 0 ? " (" + pendingUnpaid + " awaiting payment)" : ""));

        table.getItems().clear();
        for (Application application : all) {
            if (!"All".equals(filter) && !application.getStatus().getDisplayName().equals(filter)) {
                continue;
            }
            if (!search.isBlank() && !matchesSearch(application, search)) {
                continue;
            }
            table.getItems().add(application);
        }
    }

    private boolean matchesSearch(Application application, String searchLower) {
        if (application.getApplicationId().toLowerCase(Locale.ROOT).contains(searchLower)
                || application.getApplicant().getFullName().toLowerCase(Locale.ROOT).contains(searchLower)) {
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
}
