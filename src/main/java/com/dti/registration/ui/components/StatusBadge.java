package com.dti.registration.ui.components;

import com.dti.registration.model.ApplicationStatus;
import javafx.scene.control.Label;

/**
 * A small pill-shaped label showing an application status, e.g. "Pending".
 * Colours come from the stylesheet classes {@code badge-pending},
 * {@code badge-approved}, {@code badge-rejected} — one place to restyle.
 */
public class StatusBadge extends Label {

    public StatusBadge(ApplicationStatus status) {
        super(status.getDisplayName());
        getStyleClass().addAll("badge", "badge-" + status.name().toLowerCase());
    }

    /** Extra helper: badge for a fee/payment state ("Paid" / "Unpaid"). */
    public static StatusBadge forPayment(boolean paid) {
        StatusBadge badge = new StatusBadge(ApplicationStatus.PENDING);
        badge.setText(paid ? "Paid" : "Unpaid");
        badge.getStyleClass().setAll("badge", paid ? "badge-approved" : "badge-rejected");
        return badge;
    }
}
