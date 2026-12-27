package com.dti.registration.ui.components;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.util.List;

/**
 * Compact horizontal step strip for the registration wizard. Kept plain so
 * it fits the classic Swing workspace.
 */
public class StepIndicator extends JPanel {

    public StepIndicator(List<String> labels, int currentIndex) {
        setLayout(new BoxLayout(this, BoxLayout.X_AXIS));
        setOpaque(false);
        setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 2, 4, 2));
        setAlignmentX(Component.LEFT_ALIGNMENT);

        for (int i = 0; i < labels.size(); i++) {
            boolean done = i < currentIndex;
            boolean current = i == currentIndex;

            JLabel step = new JLabel((done ? "\u2713 " : (i + 1) + ". ") + labels.get(i));
            step.setFont(current ? UiHelper.boldFont() : UiHelper.baseFont());
            step.setForeground(done ? UiHelper.SUCCESS : current ? UiHelper.ACCENT : UiHelper.MUTED);
            add(step);
            if (i < labels.size() - 1) {
                add(Box.createHorizontalStrut(8));
                JLabel arrow = new JLabel(">");
                arrow.setForeground(new Color(0x888888));
                add(arrow);
                add(Box.createHorizontalStrut(8));
            }
        }
        setMaximumSize(new Dimension(Integer.MAX_VALUE, getPreferredSize().height));
    }

    /** The 5 steps of a DTI registration, at the given current step (0-based). */
    public static StepIndicator forRegistration(int currentIndex) {
        return new StepIndicator(
                List.of("Business Type", "Application", "Payment", "Staff Review", "Certificate"),
                currentIndex);
    }
}
