package com.dti.registration.ui.components;

import com.dti.registration.model.ApplicationStatus;

import javax.swing.JLabel;
import java.awt.Color;

/**
 * Plain coloured status label (no pill), matching the classic Swing look.
 */
public class StatusBadge extends JLabel {

    public StatusBadge(ApplicationStatus status) {
        super(status.getDisplayName());
        setFont(UiHelper.boldFont());
        setForeground(colorFor(status));
        setOpaque(false);
    }

    private static Color colorFor(ApplicationStatus status) {
        return switch (status) {
            case PENDING -> UiHelper.WARNING;
            case APPROVED -> UiHelper.SUCCESS;
            case REJECTED -> UiHelper.ERROR;
        };
    }

    /** Badge for a fee/payment state ("Paid" / "Unpaid"). */
    public static StatusBadge forPayment(boolean paid) {
        StatusBadge badge = new StatusBadge(paid ? ApplicationStatus.APPROVED : ApplicationStatus.REJECTED);
        badge.setText(paid ? "Paid" : "Unpaid");
        return badge;
    }
}
