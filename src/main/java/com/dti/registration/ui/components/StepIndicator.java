package com.dti.registration.ui.components;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Horizontal step indicator for the registration process:
 * simpler steps are filled/coloured as the user progresses.
 *
 * <p>Students: this is ordinary JavaFX layout code — a row of
 * circle+label columns joined by expanding spacer lines. All colours
 * come from the {@code step-*} classes in the stylesheet.</p>
 */
public class StepIndicator extends HBox {

    /**
     * @param labels        step names, left to right
     * @param currentIndex  0-based index of the current step;
     *                      steps before it are "done", after it are "todo"
     */
    public StepIndicator(List<String> labels, int currentIndex) {
        super(6);
        setAlignment(Pos.CENTER);
        getStyleClass().add("step-indicator");

        for (int i = 0; i < labels.size(); i++) {
            boolean done = i < currentIndex;
            boolean current = i == currentIndex;

            Label circle = new Label(done ? "\u2713" : String.valueOf(i + 1));
            circle.getStyleClass().add("step-circle");
            circle.getStyleClass().add(done ? "step-done" : current ? "step-current" : "step-todo");
            circle.setAlignment(Pos.CENTER);

            Label text = new Label(labels.get(i));
            text.getStyleClass().add("step-label");
            text.getStyleClass().add(current ? "step-label-current" : "step-label-todo");

            VBox step = new VBox(4, circle, text);
            step.setAlignment(Pos.CENTER);
            getChildren().add(step);

            if (i < labels.size() - 1) {
                Region line = new Region();
                line.getStyleClass().addAll("step-line", done ? "step-done" : "step-todo-line");
                // Cap the height: otherwise HBox stretches the connector into a tall block.
                line.setMinHeight(3);
                line.setMaxHeight(3);
                line.setPrefHeight(3);
                HBox.setHgrow(line, Priority.ALWAYS);
                getChildren().add(line);
            }
        }
    }

    /** The 5 steps of a DTI registration, at the given current step (0-based). */
    public static StepIndicator forRegistration(int currentIndex) {
        return new StepIndicator(
                List.of("Business Type", "Application", "Payment", "Staff Review", "Certificate"),
                currentIndex);
    }
}
