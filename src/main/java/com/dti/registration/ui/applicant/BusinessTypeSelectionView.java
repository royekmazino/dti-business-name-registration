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
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Step 1 of the registration wizard: choose the business type and enter
 * business details. The agency is decided polymorphically by the chosen
 * {@link Business} object; non-DTI types are redirected to the SEC/CDA.
 */
public class BusinessTypeSelectionView extends VBox {

    /** The four choices, in display order. Only used to build the right subclass. */
    private enum Kind {SOLE_PROPRIETORSHIP, PARTNERSHIP, CORPORATION, COOPERATIVE}

    private final ToggleGroup typeGroup = new ToggleGroup();
    private final TextField addressField = UiHelper.textField("Business address");
    private final TextField activityField = UiHelper.textField("e.g. Retail of sari-sari goods");
    private final ComboBox<TerritorialScope> scopeCombo = new ComboBox<>();
    private final Label agencyPanel = new Label();

    public BusinessTypeSelectionView(MainApp app, Applicant applicant) {
        setSpacing(16);
        setPadding(new Insets(22, 24, 24, 24));

        scopeCombo.getItems().addAll(TerritorialScope.values());
        scopeCombo.setPromptText("Choose territorial scope");
        scopeCombo.getStyleClass().add("text-input");
        scopeCombo.setMaxWidth(Double.MAX_VALUE);
        addressField.setMaxWidth(Double.MAX_VALUE);
        activityField.setMaxWidth(Double.MAX_VALUE);

        agencyPanel.getStyleClass().add("agency-panel");
        agencyPanel.setWrapText(true);

        Button continueButton = UiHelper.primaryButton("Continue");
        continueButton.setMaxWidth(Double.MAX_VALUE);
        continueButton.setOnAction(e -> handleContinue(app, applicant));

        VBox typeCard = UiHelper.card(
                UiHelper.cardTitle("Business type"),
                typeOption(Kind.SOLE_PROPRIETORSHIP, "Sole Proprietorship", "One owner · registers with DTI"),
                typeOption(Kind.PARTNERSHIP, "Partnership", "Two or more owners · registers with SEC"),
                typeOption(Kind.CORPORATION, "Corporation", "Separate legal personality · registers with SEC"),
                typeOption(Kind.COOPERATIVE, "Cooperative", "Owned by members · registers with CDA"));
        HBox.setHgrow(typeCard, Priority.ALWAYS);

        VBox detailsCard = UiHelper.card(
                UiHelper.cardTitle("Business details"),
                UiHelper.labelledField("Business address", addressField),
                UiHelper.labelledField("Business activity", activityField),
                UiHelper.labelledField("Territorial scope", scopeCombo),
                agencyPanel,
                continueButton);
        detailsCard.setPrefWidth(430);
        detailsCard.setMinWidth(380);

        HBox columns = new HBox(16, typeCard, detailsCard);
        columns.setFillHeight(true);

        // Live agency preview: rebuild the business whenever the input changes.
        typeGroup.selectedToggleProperty().addListener((obs, old, selected) -> updateAgencyPanel());
        addressField.textProperty().addListener((obs, old, value) -> updateAgencyPanel());
        activityField.textProperty().addListener((obs, old, value) -> updateAgencyPanel());
        scopeCombo.valueProperty().addListener((obs, old, value) -> updateAgencyPanel());
        updateAgencyPanel();

        getChildren().addAll(
                UiHelper.pageHeader("New registration", "Sole proprietorships only."),
                StepIndicator.forRegistration(0),
                columns);
    }

    private VBox typeOption(Kind kind, String name, String description) {
        RadioButton radio = new RadioButton(name);
        radio.setUserData(kind);
        radio.setToggleGroup(typeGroup);
        Label desc = new Label(description);
        desc.getStyleClass().add("hint-text");
        desc.setWrapText(true);
        desc.setPadding(new Insets(0, 0, 0, 24));
        VBox box = new VBox(2, radio, desc);
        box.getStyleClass().add("type-option");
        return box;
    }

    private Kind selectedKind() {
        if (typeGroup.getSelectedToggle() == null) {
            return null;
        }
        return (Kind) typeGroup.getSelectedToggle().getUserData();
    }

    /**
     * Builds the real model object for the current input, or {@code null}
     * while any required input is still missing.
     */
    private Business buildBusinessOrNull() {
        Kind kind = selectedKind();
        TerritorialScope scope = scopeCombo.getValue();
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
        agencyPanel.setManaged(show);
        if (!show) {
            return;
        }
        RegisteringAgency agency = business.getRegisteringAgency();   // polymorphic call
        if (agency.isDTI()) {
            agencyPanel.setText("DTI registration · Fee "
                    + UiHelper.money(business.getTerritorialScope().getFee()));
            setAgencyPanelStyle(true);
        } else {
            agencyPanel.setText(business.getBusinessTypeLabel() + " registers with the "
                    + agency.getCode() + ", not the DTI.");
            setAgencyPanelStyle(false);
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

    private void setAgencyPanelStyle(boolean dti) {
        agencyPanel.getStyleClass().removeAll("agency-dti", "agency-other");
        agencyPanel.getStyleClass().add(dti ? "agency-dti" : "agency-other");
    }
}
