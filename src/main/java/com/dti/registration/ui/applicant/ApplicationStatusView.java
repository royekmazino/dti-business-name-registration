package com.dti.registration.ui.applicant;

import com.dti.registration.model.Applicant;
import com.dti.registration.model.Application;
import com.dti.registration.model.ApplicationStatus;
import com.dti.registration.ui.MainApp;
import com.dti.registration.ui.components.StatusBadge;
import com.dti.registration.ui.components.StepIndicator;
import com.dti.registration.ui.components.UiHelper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.List;

/**
 * "My applications" screen: a table of the applicant's applications;
 * selecting a row shows compact details and the next action.
 */
public class ApplicationStatusView extends VBox {

    private final VBox detailCard;
    private String focusedApplicationId;

    public ApplicationStatusView(MainApp app, Applicant applicant) {
        this(app, applicant, null);
    }

    public ApplicationStatusView(MainApp app, Applicant applicant, String focusApplicationId) {
        setSpacing(16);
        setPadding(new Insets(22, 24, 24, 24));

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
        table.getColumns().add(idCol);
        table.getColumns().add(nameCol);
        table.getColumns().add(scopeCol);
        table.getColumns().add(submittedCol);
        table.getColumns().add(paymentCol);
        table.getColumns().add(statusCol);
        table.getItems().addAll(applications);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        if (applications.isEmpty()) {
            table.setPlaceholder(new Label("No applications yet."));
        }
        table.setPrefHeight(170);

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

        Button refreshButton = UiHelper.secondaryButton("Refresh");
        refreshButton.setOnAction(e -> app.showApplicationStatus(applicant, focusedApplicationId));
        VBox header = UiHelper.pageHeader("My applications", "Select an application to view details.");
        HBox.setHgrow(header, Priority.ALWAYS);
        HBox headerRow = new HBox(12, header, refreshButton);
        headerRow.setAlignment(Pos.TOP_RIGHT);

        getChildren().addAll(
                headerRow,
                StepIndicator.forRegistration(3),
                UiHelper.card(UiHelper.cardTitle("Your applications"), table),
                detailCard);
    }

    private void showPlaceholderDetail() {
        detailCard.getChildren().setAll(
                UiHelper.cardTitle("Application details"),
                new Label("Select an application to view details."));
    }

    private void showDetail(MainApp app, Applicant applicant, Application application) {
        detailCard.getChildren().clear();
        detailCard.getChildren().add(UiHelper.cardTitle("Application details"));

        Label names = new Label(String.join(" · ", application.getProposedNames()));
        names.getStyleClass().add("info-value");
        names.setWrapText(true);
        HBox heading = new HBox(10, names, new StatusBadge(application.getStatus()));
        heading.setAlignment(Pos.CENTER_LEFT);
        detailCard.getChildren().add(heading);

        VBox rows = new VBox(6);
        rows.getChildren().add(UiHelper.detailRow("Submitted", String.valueOf(application.getDateSubmitted())));
        rows.getChildren().add(UiHelper.detailRow("Business",
                application.getBusiness().getBusinessTypeLabel() + " · " + application.getBusiness().getBusinessAddress()));
        rows.getChildren().add(UiHelper.detailRow("Activity", application.getBusiness().getBusinessActivity()));
        rows.getChildren().add(UiHelper.detailRow("Scope",
                application.getBusiness().getTerritorialScope().getDisplayName() + " · "
                        + UiHelper.money(application.getBusiness().getTerritorialScope().getFee())
                        + " + PHP 30.00 stamp"));
        if (application.getInitialPayment() != null) {
            rows.getChildren().add(UiHelper.detailRow("Payment",
                    UiHelper.money(application.getInitialPayment().computeTotal())
                            + " · " + application.getInitialPayment().getMethod().getDisplayName()
                            + " · " + application.getInitialPayment().getPaymentDate()
                            + " · Ref " + application.getInitialPayment().getReferenceNo()));
        } else {
            rows.getChildren().add(UiHelper.detailRow("Payment", "Not paid"));
        }
        if (application.getReviewer() != null) {
            rows.getChildren().add(UiHelper.detailRow("Reviewed",
                    application.getReviewer().getUsername() + " · " + application.getDateDecided()));
        }
        if (application.getStatus() == ApplicationStatus.REJECTED) {
            rows.getChildren().add(UiHelper.detailRow("Rejection reason", application.getRejectionReason()));
        }
        if (application.getCurrentCertificate() != null) {
            rows.getChildren().add(UiHelper.detailRow("Certificate",
                    application.getCurrentCertificate().getCertificateNo() + " · valid until "
                            + application.getCurrentCertificate().getExpiryDate()
                            + (application.getCurrentCertificate().isExpiredOn(LocalDate.now()) ? " (expired)" : "")));
        }
        detailCard.getChildren().add(rows);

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
