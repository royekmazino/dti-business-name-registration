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
import javafx.scene.layout.VBox;

/**
 * Step 1 of the registration wizard (Phase 5): choose the business type,
 * then give the business address, activity, and territorial scope.
 *
 * <p>The agency decision is the model's job: this screen builds the actual
 * {@link Business} subclass the user picked and asks it
 * {@code getRegisteringAgency()} (polymorphism). If the agency is not the
 * DTI, we stop here and point the user to the SEC or CDA — no application
 * is created, and there is no {@code if-else} on type names anywhere.
 * The agency panel updates live as the user types/selects.</p>
 */
public class BusinessTypeSelectionView extends VBox {

    /** The four choices, in display order. Only used to build the right subclass. */
    private enum Kind {SOLE_PROPRIETORSHIP, PARTNERSHIP, CORPORATION, COOPERATIVE}

    private final ToggleGroup typeGroup = new ToggleGroup();
    private final TextField addressField = UiHelper.textField("Business address");
    private final TextField activityField = UiHelper.textField("e.g. Retail of sari-sari goods, food stall, online selling");
    private final ComboBox<TerritorialScope> scopeCombo = new ComboBox<>();
    private final Label agencyPanel = new Label();

    public BusinessTypeSelectionView(MainApp app, Applicant applicant) {
        setSpacing(16);
        setPadding(new Insets(24));

        scopeCombo.getItems().addAll(TerritorialScope.values());
        scopeCombo.setPromptText("Choose territorial scope (determines the fee)");
        scopeCombo.getStyleClass().add("text-input");
        scopeCombo.setMaxWidth(Double.MAX_VALUE);

        agencyPanel.getStyleClass().addAll("agency-panel");
        agencyPanel.setWrapText(true);

        Button continueButton = UiHelper.primaryButton("Continue");
        continueButton.setOnAction(e -> handleContinue(app, applicant));

        VBox typeCard = UiHelper.card(
                UiHelper.cardTitle("1. What type of business is it?"),
                typeOption(Kind.SOLE_PROPRIETORSHIP, "Sole Proprietorship",
                        "Owned and managed by one person, who is personally responsible for its debts. Registers with the DTI."),
                typeOption(Kind.PARTNERSHIP, "Partnership",
                        "Owned by two or more persons who put in money, property, or work. Registers with the SEC."),
                typeOption(Kind.CORPORATION, "Corporation",
                        "Has its own legal personality, separate from its owners. Registers with the SEC."),
                typeOption(Kind.COOPERATIVE, "Cooperative",
                        "Owned and run by its members. Registers with the CDA (Cooperative Development Authority)."));

        VBox detailsCard = UiHelper.card(
                UiHelper.cardTitle("2. Business details"),
                UiHelper.labelledField("Business address", addressField),
                UiHelper.labelledField("Business activity", activityField),
                UiHelper.labelledField("Territorial scope", scopeCombo),
                agencyPanel,
                continueButton);

        // Live agency preview: rebuild the business whenever the input changes.
        typeGroup.selectedToggleProperty().addListener((obs, old, selected) -> updateAgencyPanel());
        addressField.textProperty().addListener((obs, old, value) -> updateAgencyPanel());
        activityField.textProperty().addListener((obs, old, value) -> updateAgencyPanel());
        scopeCombo.valueProperty().addListener((obs, old, value) -> updateAgencyPanel());
        updateAgencyPanel();

        getChildren().addAll(
                UiHelper.pageHeader("New business name registration",
                        "Only sole proprietorships are registered with the DTI. Choose your business type to continue."),
                StepIndicator.forRegistration(0),
                typeCard,
                detailsCard);
    }

    private VBox typeOption(Kind kind, String name, String description) {
        RadioButton radio = new RadioButton(name);
        radio.setUserData(kind);
        radio.setToggleGroup(typeGroup);
        Label desc = new Label(description);
        desc.getStyleClass().add("hint-text");
        desc.setWrapText(true);
        desc.setPadding(new Insets(0, 0, 0, 24));
        return new VBox(2, radio, desc);
    }

    private Kind selectedKind() {
        if (typeGroup.getSelectedToggle() == null) {
            return null;
        }
        return (Kind) typeGroup.getSelectedToggle().getUserData();
    }

    /**
     * Builds the real model object for the current input, or {@code null}
     * while any required input is still missing. No placeholders, no dummies.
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
        if (business == null) {
            agencyPanel.setText(selectedKind() == null
                    ? "Select a business type above. We will tell you right away which agency handles it."
                    : "Now enter the business address, activity, and territorial scope to check the agency.");
            setAgencyPanelStyle(false);
            return;
        }
        RegisteringAgency agency = business.getRegisteringAgency();   // <-- the polymorphic call
        if (agency.isDTI()) {
            agencyPanel.setText("Good news: a " + business.getBusinessTypeLabel()
                    + " registers with the DTI (" + agency.getFullName()
                    + "). Registration fee for " + business.getTerritorialScope().getDisplayName()
                    + ": " + UiHelper.money(business.getTerritorialScope().getFee())
                    + ". Click Continue to propose your business names.");
            setAgencyPanelStyle(true);
        } else {
            agencyPanel.setText("Please register with the " + agency.getCode()
                    + " (" + agency.getFullName() + ") instead. A "
                    + business.getBusinessTypeLabel() + " cannot be registered with the DTI, "
                    + "so this system cannot accept it.");
            setAgencyPanelStyle(false);
        }
    }

    private void handleContinue(MainApp app, Applicant applicant) {
        Business business = buildBusinessOrNull();
        if (business == null) {
            UiHelper.showError("Incomplete details",
                    "Please choose a business type and enter the business address, "
                            + "business activity, and territorial scope.");
            return;
        }
        RegisteringAgency agency = business.getRegisteringAgency();
        if (!agency.isDTI()) {
            UiHelper.showInfo("Register with the " + agency.getCode(),
                    "A " + business.getBusinessTypeLabel() + " is registered with the "
                            + agency.getCode() + " (" + agency.getFullName() + "), not the DTI.\n\n"
                            + "Please file your registration with that agency instead. "
                            + "This system only handles DTI sole proprietorship registrations.");
            return;
        }
        app.showApplicationForm(applicant, business);
    }

    private void setAgencyPanelStyle(boolean dti) {
        agencyPanel.getStyleClass().removeAll("agency-dti", "agency-other");
        agencyPanel.getStyleClass().add(dti ? "agency-dti" : "agency-other");
    }
}
