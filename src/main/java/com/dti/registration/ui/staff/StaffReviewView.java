package com.dti.registration.ui.staff;

import com.dti.registration.model.Application;
import com.dti.registration.model.ApplicationStatus;
import com.dti.registration.model.DTIStaff;
import com.dti.registration.model.Payment;
import com.dti.registration.service.ValidationException;
import com.dti.registration.ui.MainApp;
import com.dti.registration.ui.components.StatusBadge;
import com.dti.registration.ui.components.UiHelper;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextArea;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * DTI staff review screen: details on the left, payment record and decision
 * controls on the right (landscape two-column layout).
 */
public class StaffReviewView extends VBox {

    public StaffReviewView(MainApp app, DTIStaff staff, Application application) {
        setSpacing(16);
        setPadding(new Insets(22, 24, 24, 24));

        boolean pending = application.getStatus() == ApplicationStatus.PENDING;
        boolean paid = application.isPaid();

        Button backButton = UiHelper.secondaryButton("Back");
        backButton.setOnAction(e -> app.showStaffApplications(staff));
        VBox header = UiHelper.pageHeader("Review application", application.getApplicationId());
        HBox.setHgrow(header, Priority.ALWAYS);
        HBox headerRow = new HBox(12, header, new StatusBadge(application.getStatus()), backButton);

        VBox ownerCard = UiHelper.card(
                UiHelper.cardTitle("Applicant"),
                UiHelper.detailRow("Name", application.getApplicant().getFullName()),
                UiHelper.detailRow("Username", application.getApplicant().getUsername()),
                UiHelper.detailRow("Birth date", String.valueOf(application.getApplicant().getBirthDate())),
                UiHelper.detailRow("Citizenship", application.getApplicant().getCitizenship()),
                UiHelper.detailRow("TIN", application.getApplicant().getTin()),
                UiHelper.detailRow("Address", application.getApplicant().getResidentialAddress()));

        VBox businessCard = UiHelper.card(
                UiHelper.cardTitle("Business"),
                UiHelper.detailRow("Type", application.getBusiness().getBusinessTypeLabel()),
                UiHelper.detailRow("Scope", application.getBusiness().getTerritorialScope().getDisplayName()
                        + " · " + UiHelper.money(application.getBusiness().getTerritorialScope().getFee())),
                UiHelper.detailRow("Address", application.getBusiness().getBusinessAddress()),
                UiHelper.detailRow("Activity", application.getBusiness().getBusinessActivity()),
                UiHelper.detailRow("Submitted", String.valueOf(application.getDateSubmitted())));

        VBox left = new VBox(16, ownerCard, businessCard);
        HBox.setHgrow(left, Priority.ALWAYS);

        VBox right = new VBox(16, paymentCard(application));
        right.getChildren().add(pending ? decisionCard(app, staff, application, paid) : decidedCard(application));
        right.setPrefWidth(440);
        right.setMinWidth(390);

        HBox columns = new HBox(16, left, right);
        columns.setFillHeight(true);

        getChildren().addAll(headerRow, columns);
    }

    private VBox paymentCard(Application application) {
        if (application.getInitialPayment() != null) {
            Payment payment = application.getInitialPayment();
            VBox rows = new VBox(6,
                    UiHelper.detailRow("Amount", UiHelper.money(payment.computeTotal())),
                    UiHelper.detailRow("Method", payment.getMethod().getDisplayName()),
                    UiHelper.detailRow("Date", String.valueOf(payment.getPaymentDate())),
                    UiHelper.detailRow("Reference", payment.getReferenceNo()));
            return UiHelper.card(UiHelper.cardTitle("Payment"), rows);
        }
        Label unpaid = new Label("Not paid — cannot be decided yet.");
        unpaid.getStyleClass().add("warning-text");
        unpaid.setWrapText(true);
        return UiHelper.card(UiHelper.cardTitle("Payment"), unpaid);
    }

    private VBox decisionCard(MainApp app, DTIStaff staff, Application application, boolean paid) {
        ToggleGroup nameGroup = new ToggleGroup();
        VBox nameOptions = new VBox(6);
        RadioButton firstRadio = null;
        for (String name : application.getProposedNames()) {
            RadioButton radio = new RadioButton(name);
            radio.setUserData(name);
            radio.setToggleGroup(nameGroup);
            if (firstRadio == null) {
                firstRadio = radio;
            }
            nameOptions.getChildren().add(radio);
        }
        if (firstRadio != null) {
            nameGroup.selectToggle(firstRadio);
        }

        Button approveButton = UiHelper.primaryButton("Approve application");
        approveButton.setMaxWidth(Double.MAX_VALUE);
        approveButton.setDisable(!paid);
        approveButton.setOnAction(e -> {
            String chosenName = (String) nameGroup.getSelectedToggle().getUserData();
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
                app.showStaffApplications(staff);
            } catch (ValidationException | IllegalArgumentException ex) {
                UiHelper.showError("Cannot approve", ex.getMessage());
            }
        });

        TextArea reasonArea = new TextArea();
        reasonArea.setPromptText("Reason (required, shown to the applicant)");
        reasonArea.setPrefRowCount(3);
        reasonArea.getStyleClass().add("text-input");

        Button rejectButton = UiHelper.dangerButton("Reject application");
        rejectButton.setMaxWidth(Double.MAX_VALUE);
        rejectButton.setDisable(!paid);
        rejectButton.setOnAction(e -> {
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
                app.showStaffApplications(staff);
            } catch (ValidationException | IllegalArgumentException ex) {
                UiHelper.showError("Cannot reject", ex.getMessage());
            }
        });

        Label disabledNote = new Label(paid ? "" : "Approve / Reject are disabled until the applicant has paid.");
        disabledNote.getStyleClass().add("hint-text");
        disabledNote.setVisible(!paid);
        disabledNote.setManaged(!paid);

        return UiHelper.card(
                UiHelper.cardTitle("Decision"),
                UiHelper.labelledField("Approve a name", nameOptions),
                approveButton,
                new javafx.scene.control.Separator(),
                UiHelper.labelledField("Or reject with a reason", reasonArea),
                rejectButton,
                disabledNote);
    }

    private VBox decidedCard(Application application) {
        VBox rows = new VBox(6);
        if (application.getReviewer() != null) {
            rows.getChildren().add(UiHelper.detailRow("Decided by",
                    application.getReviewer().getUsername() + " · " + application.getDateDecided()));
        }
        if (application.getStatus() == ApplicationStatus.REJECTED) {
            rows.getChildren().add(UiHelper.detailRow("Reason", application.getRejectionReason()));
        }
        if (application.getCurrentCertificate() != null) {
            rows.getChildren().add(UiHelper.detailRow("Certificate",
                    application.getCurrentCertificate().getCertificateNo()
                            + " · valid until " + application.getCurrentCertificate().getExpiryDate()));
        }
        return UiHelper.card(UiHelper.cardTitle("Decision"), rows);
    }
}
