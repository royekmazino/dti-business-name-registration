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
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * DTI staff review screen (Phase 6): full application details, the payment
 * record, and the decision controls.
 *
 * <p>Approve: pick which proposed name to approve (radio list, default the
 * first) → confirmation → ReviewService issues the 5-year certificate.
 * Reject: type the reason (required, shown to the applicant) → confirmation.
 * Both buttons are disabled until the fee is paid, and hidden once decided.</p>
 */
public class StaffReviewView extends VBox {

    public StaffReviewView(MainApp app, DTIStaff staff, Application application) {
        setSpacing(16);
        setPadding(new Insets(24));

        boolean pending = application.getStatus() == ApplicationStatus.PENDING;
        boolean paid = application.isPaid();

        HBox heading = new HBox(10,
                UiHelper.pageHeader("Review application " + application.getApplicationId(), null),
                new StatusBadge(application.getStatus()));

        // ----- Applicant / owner -----
        GridPane ownerGrid = new GridPane();
        ownerGrid.setHgap(24);
        ownerGrid.setVgap(8);
        ownerGrid.add(UiHelper.readonlyField("Applicant", application.getApplicant().getFullName()), 0, 0);
        ownerGrid.add(UiHelper.readonlyField("Username", application.getApplicant().getUsername()), 1, 0);
        ownerGrid.add(UiHelper.readonlyField("Date of birth", String.valueOf(application.getApplicant().getBirthDate())), 0, 1);
        ownerGrid.add(UiHelper.readonlyField("Citizenship", application.getApplicant().getCitizenship()), 1, 1);
        ownerGrid.add(UiHelper.readonlyField("TIN", application.getApplicant().getTin()), 0, 2);
        ownerGrid.add(UiHelper.readonlyField("Residential address", application.getApplicant().getResidentialAddress()), 1, 2);

        // ----- Business + proposed names -----
        StringBuilder namesText = new StringBuilder();
        for (int i = 0; i < application.getProposedNames().size(); i++) {
            namesText.append(i + 1).append(". ").append(application.getProposedNames().get(i)).append("\n");
        }
        GridPane businessGrid = new GridPane();
        businessGrid.setHgap(24);
        businessGrid.setVgap(8);
        businessGrid.add(UiHelper.readonlyField("Business type", application.getBusiness().getBusinessTypeLabel()), 0, 0);
        businessGrid.add(UiHelper.readonlyField("Territorial scope",
                application.getBusiness().getTerritorialScope().getDisplayName() + " - "
                        + UiHelper.money(application.getBusiness().getTerritorialScope().getFee())), 1, 0);
        businessGrid.add(UiHelper.readonlyField("Business address", application.getBusiness().getBusinessAddress()), 0, 1);
        businessGrid.add(UiHelper.readonlyField("Business activity", application.getBusiness().getBusinessActivity()), 1, 1);
        businessGrid.add(UiHelper.readonlyField("Submitted", String.valueOf(application.getDateSubmitted())), 0, 2);
        businessGrid.add(UiHelper.readonlyField("Proposed names", namesText.toString().trim()), 1, 2);

        // ----- Payment record -----
        VBox paymentCard;
        if (application.getInitialPayment() != null) {
            Payment payment = application.getInitialPayment();
            Label paymentText = new Label(
                    "Paid: " + UiHelper.money(payment.computeTotal()) + " (fee "
                            + UiHelper.money(payment.getBaseFee()) + " + stamp tax "
                            + UiHelper.money(payment.getDocumentaryStampTax())
                            + (payment.getLateFee() > 0 ? " + late fee " + UiHelper.money(payment.getLateFee()) : "")
                            + ")\nMethod: " + payment.getMethod().getDisplayName()
                            + "   ·   Date: " + payment.getPaymentDate()
                            + "   ·   Reference: " + payment.getReferenceNo());
            paymentText.getStyleClass().add("readonly-value");
            paymentText.setWrapText(true);
            paymentCard = UiHelper.card(UiHelper.cardTitle("Payment record"), paymentText);
        } else {
            Label unpaid = new Label("Not paid yet. This application cannot be approved or rejected "
                    + "until the applicant pays the registration fee.");
            unpaid.getStyleClass().add("warning-text");
            unpaid.setWrapText(true);
            paymentCard = UiHelper.card(UiHelper.cardTitle("Payment record"), unpaid);
        }

        Button backButton = UiHelper.secondaryButton("Back to applications");
        backButton.setOnAction(e -> app.showStaffApplications(staff));

        getChildren().addAll(
                heading,
                UiHelper.card(UiHelper.cardTitle("Applicant / owner information"), ownerGrid),
                UiHelper.card(UiHelper.cardTitle("Business and proposed names"), businessGrid),
                paymentCard);

        // ----- Decision area -----
        if (pending) {
            getChildren().add(decisionCard(app, staff, application, paid));
        } else {
            getChildren().add(decidedCard(application));
        }
        getChildren().add(backButton);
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
        reasonArea.setPromptText("Reason for rejection (required - shown to the applicant)");
        reasonArea.setPrefRowCount(3);
        reasonArea.getStyleClass().add("text-input");

        Button rejectButton = UiHelper.dangerButton("Reject application");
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

        Label disabledNote = new Label(paid ? "" :
                "Approve / Reject are disabled until the applicant has paid.");
        disabledNote.getStyleClass().add("hint-text");

        return UiHelper.card(
                UiHelper.cardTitle("Decision"),
                UiHelper.labelledField("Approve this proposed name", nameOptions),
                approveButton,
                new javafx.scene.control.Separator(),
                UiHelper.labelledField("Or reject with a reason", reasonArea),
                rejectButton,
                disabledNote);
    }

    private VBox decidedCard(Application application) {
        StringBuilder text = new StringBuilder();
        text.append("Status: ").append(application.getStatus().getDisplayName()).append("\n");
        if (application.getReviewer() != null) {
            text.append("Decided by: ").append(application.getReviewer().getUsername())
                    .append(" on ").append(application.getDateDecided()).append("\n");
        }
        if (application.getStatus() == ApplicationStatus.REJECTED) {
            text.append("Reason: ").append(application.getRejectionReason());
        }
        if (application.getCurrentCertificate() != null) {
            text.append("Certificate: ").append(application.getCurrentCertificate().getCertificateNo())
                    .append(" - valid until ").append(application.getCurrentCertificate().getExpiryDate());
        }
        Label label = new Label(text.toString());
        label.getStyleClass().add("readonly-value");
        label.setWrapText(true);
        return UiHelper.card(UiHelper.cardTitle("Decision"), label);
    }
}
