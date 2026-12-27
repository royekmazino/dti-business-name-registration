package com.dti.registration.ui.components;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundImage;
import javafx.scene.layout.BackgroundPosition;
import javafx.scene.layout.BackgroundRepeat;
import javafx.scene.layout.BackgroundSize;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.Locale;

/**
 * Small shared UI helpers: money formatting, friendly alerts, and common
 * form-field builders. Keeping these in ONE place is what makes every
 * screen's errors, buttons, and spacing consistent (Phase 7 styling goal).
 */
public final class UiHelper {

    private UiHelper() {
    }

    // ----- Formatting -----

    /** Formats an amount the way DTI receipts do, e.g. {@code PHP 1,030.00}. */
    public static String money(double amount) {
        return String.format(Locale.US, "PHP %,.2f", amount);
    }

    // ----- Dialogs -----

    public static void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /** @return {@code true} if the user clicked OK/Yes on a confirmation dialog */
    public static boolean confirm(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        ButtonType result = alert.showAndWait().orElse(ButtonType.CANCEL);
        return result == ButtonType.OK;
    }

    // ----- Form builders -----

    /** A label above a control, as one vertical block with consistent spacing. */
    public static VBox labelledField(String labelText, Node control) {
        Label label = new Label(labelText);
        label.getStyleClass().add("field-label");
        VBox box = new VBox(4, label, control);
        return box;
    }

    public static TextField textField(String prompt) {
        TextField field = new TextField();
        field.setPromptText(prompt);
        field.getStyleClass().add("text-input");
        return field;
    }

    public static PasswordField passwordField(String prompt) {
        PasswordField field = new PasswordField();
        field.setPromptText(prompt);
        field.getStyleClass().add("text-input");
        return field;
    }

    /** Read-only display of a value (used for owner/business summaries on forms). */
    public static VBox readonlyField(String labelText, String value) {
        Label valueLabel = new Label(value == null || value.isBlank() ? "-" : value);
        valueLabel.getStyleClass().add("readonly-value");
        valueLabel.setWrapText(true);
        return labelledField(labelText, valueLabel);
    }

    /** Compact label-on-left, value-on-right row for detail and account cards. */
    public static HBox detailRow(String labelText, String value) {
        Label label = new Label(labelText);
        label.getStyleClass().add("detail-label");
        label.setMinWidth(96);
        Label valueLabel = new Label(value == null || value.isBlank() ? "-" : value);
        valueLabel.getStyleClass().add("info-value");
        valueLabel.setWrapText(true);
        HBox.setHgrow(valueLabel, Priority.ALWAYS);
        HBox row = new HBox(12, label, valueLabel);
        row.getStyleClass().add("detail-row");
        return row;
    }

    /** Label on the left, amount on the right. {@code total} emphasises the final amount. */
    public static HBox amountRow(String labelText, String value, boolean total) {
        Label label = new Label(labelText);
        label.getStyleClass().add(total ? "amount-total" : "amount-label");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add(total ? "amount-total" : "amount-value");
        HBox row = new HBox(12, label, spacer, valueLabel);
        row.getStyleClass().add("amount-row");
        if (total) {
            row.getStyleClass().add("amount-row-total");
        }
        return row;
    }

    // ----- Buttons -----

    public static Button primaryButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().addAll("button", "primary-button");
        return button;
    }

    public static Button secondaryButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().addAll("button", "secondary-button");
        return button;
    }

    public static Button dangerButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().addAll("button", "danger-button");
        return button;
    }

    /** A section heading inside a card. */
    public static Label cardTitle(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("card-title");
        return label;
    }

    /** A white rounded card (padding included) used by every screen. */
    public static VBox card(Node... children) {
        VBox card = new VBox(10, children);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(16));
        return card;
    }

    /** Standard page heading block: title + gold accent bar + optional subtitle. */
    public static VBox pageHeader(String title, String subtitle) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("page-title");
        Region accent = new Region();
        accent.getStyleClass().add("title-accent");
        accent.setPrefWidth(72);
        accent.setPrefHeight(4);
        VBox header = new VBox(6, titleLabel, accent);
        if (subtitle != null && !subtitle.isBlank()) {
            Label subtitleLabel = new Label(subtitle);
            subtitleLabel.getStyleClass().add("page-subtitle");
            subtitleLabel.setWrapText(true);
            header.getChildren().add(subtitleLabel);
        }
        return header;
    }

    /**
     * Sets a classpath image as a cover-filling background (scales with the
     * window, crops overflow). Falls back to a blue gradient if the image is missing.
     */
    public static void applyCoverBackground(Region region, String resourcePath) {
        java.net.URL url = UiHelper.class.getResource(resourcePath);
        if (url == null) {
            region.setStyle("-fx-background-color: linear-gradient(to bottom right, #062d52, #0e6ba8);");
            return;
        }
        Image image = new Image(url.toExternalForm());
        BackgroundSize cover = new BackgroundSize(1.0, 1.0, true, true, false, true);
        region.setBackground(new Background(new BackgroundImage(image,
                BackgroundRepeat.NO_REPEAT, BackgroundRepeat.NO_REPEAT, BackgroundPosition.CENTER, cover)));
    }

    /**
     * The official DTI logo (from dti.gov.ph) on a white rounded plate,
     * used on the login brand panel, the sidebar, and the certificate.
     *
     * @param width display width in pixels (height follows the image ratio)
     * @return the plate, or a simple "DTI" text plate if the image is missing
     */
    public static StackPane logoPlate(double width) {
        StackPane plate = new StackPane();
        plate.getStyleClass().add("brand-logo-plate");
        java.net.URL url = UiHelper.class.getResource("/images/dti-logo.png");
        if (url != null) {
            Image image = new Image(url.toExternalForm(), width, 0, true, true);
            ImageView view = new ImageView(image);
            view.setSmooth(true);
            plate.getChildren().add(view);
        } else {
            Label fallback = new Label("DTI");
            fallback.getStyleClass().add("logo-fallback-text");
            plate.getChildren().add(fallback);
        }
        return plate;
    }
}
