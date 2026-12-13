package com.dti.registration.ui.applicant;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.ApplicationStatus;
import com.dti.registration.ui.MainApp;
import com.dti.registration.ui.components.StatusBadge;
import com.dti.registration.ui.components.StepIndicator;
import com.dti.registration.ui.components.UiHelper;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.List;

/**
 * "Application status" screen (Phase 5): a table of the applicant's
 * applications; selecting a row shows full details and the next action
 * (Pay / View Certificate / Renew). {@code focusApplicationId} pre-selects
 * an application (used right after paying).
 */
public class ApplicationStatusView extends VBox {

    private final VBox detailCard;
    private String focusedApplicationId;

    public ApplicationStatusView(MainApp app, Applicant applicant) {
        this(app, applicant, null);
    }

    public ApplicationStatusView(MainApp app, Applicant applicant, String focusApplicationId) {
        setSpacing(16);
        setPadding(new Insets(24));

        List<Application> applications = app.getApplicationService().getApplicationsForApplicant(applicant);

        TableView<Application> table = new TableView<>();
        table.getStyleClass().add("data-table");

        TableColumn<Application, String> idCol = new TableColumn<>("Application");
        idCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getApplicationId()));
        TableColumn<Application, String> nameCol = new TableColumn<>("Business name");
        nameCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getBusiness().getRegisteredBusinessName() != null
                        ? c.getValue().getBusiness().getRegisteredBusinessName()
                        : String.join(" / ", c.getValue().getProposedNames())));
        TableColumn<Application, String> scopeCol = new TableColumn<>("Scope");
        scopeCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getBusiness().getTerritorialScope().getDisplayName()));
        TableColumn<Application, String> submittedCol = new TableColumn<>("Submitted");
        submittedCol.setCellValueFactory(c -> new SimpleStringProperty(
                String.valueOf(c.getValue().getDateSubmitted())));
        TableColumn<Application, String> paymentCol = new TableColumn<>("Payment");
        paymentCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().isPaid() ? "Paid" : "Unpaid"));
        TableColumn<Application, ApplicationStatus> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getStatus()));
        statusCol.setCellFactory(col -> new javafx.scene.control.TableCell<>() {
            @Override
            protected void updateItem(ApplicationStatus status, boolean empty) {
                super.updateItem(status, empty);
                setText(null);
                setGraphic(empty || status == null ? null : new StatusBadge(status));
            }
        });

        // Individual adds (not addAll(varargs)) avoid JavaFX's generic-array warning.
        table.getColumns().add(idCol);
        table.getColumns().add(nameCol);
        table.getColumns().add(scopeCol);
        table.getColumns().add(submittedCol);
        table.getColumns().add(paymentCol);
        table.getColumns().add(statusCol);
        table.getItems().addAll(applications);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        if (applications.isEmpty()) {
            table.setPlaceholder(new Label("No applications yet. Start a new registration from the Dashboard."));
        }

        detailCard = UiHelper.card(UiHelper.cardTitle("Application details"));
        showPlaceholderDetail();

        Application focus = null;
        if (focusApplicationId != null) {
            for (Application application : applications) {
                if (application.getApplicationId().equals(focusApplicationId)) {
                    focus = application;
                    break;
                }
            }
        }
        Application preselect = focus;
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (selected != null) {
                focusedApplicationId = selected.getApplicationId();
                showDetail(app, applicant, selected);
            }
        });
        if (preselect != null) {
            table.getSelectionModel().select(preselect);
            showDetail(app, applicant, preselect);
        } else if (!applications.isEmpty()) {
            table.getSelectionModel().selectFirst();
        }

        // Refresh re-fetches from the server (network mode) or local data, so a
        // decision made by staff on another device shows up here.
        Button refreshButton = UiHelper.secondaryButton("Refresh");
        refreshButton.setOnAction(e -> app.showApplicationStatus(applicant, focusedApplicationId));

        getChildren().addAll(
                new HBox(12,
                        UiHelper.pageHeader("My applications",
                                "Track each application from payment to approval. Select a row for details."),
                        refreshButton),
                StepIndicator.forRegistration(3),
                UiHelper.card(UiHelper.cardTitle("Your applications"), table),
                detailCard);
    }

    private void showPlaceholderDetail() {
        detailCard.getChildren().setAll(
                UiHelper.cardTitle("Application details"),
                new Label("Select an application above to see its details."));
    }

    private void showDetail(MainApp app, Applicant applicant, Application application) {
        detailCard.getChildren().clear();
        detailCard.getChildren().add(UiHelper.cardTitle("Application details"));

        HBox heading = new HBox(10,
                new Label(application.getApplicationId() + " - " + String.join(", ", application.getProposedNames())),
                new StatusBadge(application.getStatus()));
        detailCard.getChildren().add(heading);

        StringBuilder text = new StringBuilder();
        text.append("Submitted: ").append(application.getDateSubmitted()).append("\n");
        text.append("Business: ").append(application.getBusiness().getBusinessTypeLabel())
                .append(" - ").append(application.getBusiness().getBusinessAddress()).append("\n");
        text.append("Activity: ").append(application.getBusiness().getBusinessActivity()).append("\n");
        text.append("Scope: ").append(application.getBusiness().getTerritorialScope().getDisplayName())
                .append(" (").append(UiHelper.money(application.getBusiness().getTerritorialScope().getFee()))
                .append(" + PHP 30.00 stamp tax)\n");
        if (application.getInitialPayment() != null) {
            text.append("Payment: ").append(UiHelper.money(application.getInitialPayment().computeTotal()))
                    .append(" - ").append(application.getInitialPayment().getMethod().getDisplayName())
                    .append(" on ").append(application.getInitialPayment().getPaymentDate())
                    .append(" (Ref ").append(application.getInitialPayment().getReferenceNo()).append(")\n");
        } else {
            text.append("Payment: not paid yet\n");
        }
        if (application.getReviewer() != null) {
            text.append("Reviewed by: ").append(application.getReviewer().getUsername())
                    .append(" on ").append(application.getDateDecided()).append("\n");
        }
        if (application.getStatus() == ApplicationStatus.REJECTED) {
            text.append("Reason for rejection: ").append(application.getRejectionReason()).append("\n");
        }
        if (application.getCurrentCertificate() != null) {
            text.append("Certificate: ").append(application.getCurrentCertificate().getCertificateNo())
                    .append(" - valid until ").append(application.getCurrentCertificate().getExpiryDate())
                    .append(application.getCurrentCertificate().isExpiredOn(LocalDate.now()) ? " (expired)" : "");
        }

        Label details = new Label(text.toString());
        details.getStyleClass().add("readonly-value");
        details.setWrapText(true);
        detailCard.getChildren().add(details);

        // Next action for this application.
        HBox actions = new HBox(10);
        if (application.getStatus() == ApplicationStatus.PENDING && !application.isPaid()) {
            Button pay = UiHelper.primaryButton("Pay now");
            pay.setOnAction(e -> app.showPayment(applicant, application));
            actions.getChildren().add(pay);
        }
        if (application.getStatus() == ApplicationStatus.APPROVED && application.getCurrentCertificate() != null) {
            Button viewCert = UiHelper.primaryButton("View certificate");
            viewCert.setOnAction(e -> app.showCertificate(applicant, application));
            actions.getChildren().add(viewCert);
            if (application.getCurrentCertificate().isDueForRenewalOn(LocalDate.now())) {
                Button renew = UiHelper.secondaryButton("Renew registration");
                renew.setOnAction(e -> app.showRenewal(applicant, application));
                actions.getChildren().add(renew);
            }
        }
        if (!actions.getChildren().isEmpty()) {
            detailCard.getChildren().add(actions);
        }
    }
}
