package com.dti.registration.ui;

import com.dti.registration.service.ValidationException;
import com.dti.registration.ui.components.UiHelper;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Applicant registration screen in the same classic Swing style as login:
 * a header bar, one etched form panel, and plain fields.
 */
public class RegisterView extends JPanel {

    public RegisterView(MainApp app) {
        setLayout(new BorderLayout());
        setBackground(UiHelper.BG);

        add(buildTopBar(app), BorderLayout.NORTH);

        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setBackground(UiHelper.BG);

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(UiHelper.BG);
        card.setBorder(UiHelper.etchedBorder());

        JLabel title = new JLabel("Create Applicant Account");
        title.setFont(UiHelper.boldFont(18f));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel formSub = new JLabel("Used for your business name application.");
        formSub.setFont(UiHelper.baseFont());
        formSub.setForeground(UiHelper.MUTED);
        formSub.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel modeNote = new JLabel(app.isRemoteConnected()
                ? "Server mode \u00b7 account stored on "
                + app.getConnectionDescription().replace("Connected to server ", "")
                : "Local mode \u00b7 account stored on this device");
        modeNote.setFont(UiHelper.baseFont().deriveFont(11f));
        modeNote.setForeground(UiHelper.MUTED);
        modeNote.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField fullNameField = UiHelper.textField("e.g. Maria Clara Dela Cruz");
        JTextField usernameField = UiHelper.textField("Choose a username");
        JPasswordField passwordField = UiHelper.passwordField("At least 8 characters, with a letter and a number");
        JPasswordField confirmField = UiHelper.passwordField("Repeat your password");
        JTextField birthDateField = UiHelper.textField("YYYY-MM-DD");
        JTextField citizenshipField = UiHelper.textField("e.g. Filipino");
        JTextField tinField = UiHelper.textField("Tax Identification Number");
        JTextField addressField = UiHelper.textField("House no., street, barangay, city/municipality, province");

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 4, 4, 4);
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.anchor = GridBagConstraints.NORTHWEST;

        addSectionLabel(grid, "ACCOUNT", 0, 0);
        addField(grid, fieldBox("Full name", fullNameField), 0, 1, 0.5);
        addField(grid, fieldBox("Username", usernameField), 1, 1, 0.5);
        addField(grid, fieldBox("Password", passwordField), 0, 2, 0.5);
        addField(grid, fieldBox("Confirm password", confirmField), 1, 2, 0.5);
        addSectionLabel(grid, "PERSONAL INFORMATION", 0, 3);
        addField(grid, fieldBox("Date of birth (YYYY-MM-DD)", birthDateField), 0, 4, 0.5);
        addField(grid, fieldBox("Citizenship", citizenshipField), 1, 4, 0.5);
        addField(grid, fieldBox("TIN", tinField), 0, 5, 0.5);
        addField(grid, fieldBox("Residential address", addressField), 1, 5, 0.5);

        JLabel errorLabel = new JLabel(" ");
        errorLabel.setFont(UiHelper.boldFont());
        errorLabel.setForeground(UiHelper.ERROR);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton backButton = UiHelper.secondaryButton("BACK TO LOG IN");
        backButton.setPreferredSize(new Dimension(150, 30));
        backButton.addActionListener(e -> app.showLogin());

        JButton registerButton = UiHelper.primaryButton("REGISTER");
        registerButton.setPreferredSize(new Dimension(130, 30));
        registerButton.addActionListener(e -> {
            if (isBlank(fullNameField) || isBlank(usernameField) || isBlank(addressField)
                    || isBlank(citizenshipField) || isBlank(tinField) || isBlank(birthDateField)
                    || passwordField.getPassword().length == 0) {
                errorLabel.setText("Please fill in all fields, including your date of birth.");
                return;
            }
            LocalDate birthDate;
            try {
                birthDate = LocalDate.parse(birthDateField.getText().trim());
            } catch (DateTimeParseException ex) {
                errorLabel.setText("Enter date of birth as YYYY-MM-DD (for example 2000-01-31).");
                return;
            }
            if (birthDate.isAfter(LocalDate.now())) {
                errorLabel.setText("Date of birth cannot be in the future.");
                return;
            }
            String password = new String(passwordField.getPassword());
            if (!password.equals(new String(confirmField.getPassword()))) {
                errorLabel.setText("Passwords do not match.");
                return;
            }
            try {
                app.getAuthService().registerApplicant(
                        usernameField.getText(), password,
                        fullNameField.getText(), addressField.getText(),
                        birthDate, citizenshipField.getText(), tinField.getText());
                UiHelper.showInfo("Account created", "Your applicant account has been created. Please log in.");
                app.showLogin();
            } catch (ValidationException | IllegalArgumentException ex) {
                errorLabel.setText(ex.getMessage());
            }
        });

        JPanel buttons = new JPanel(new BorderLayout());
        buttons.setOpaque(false);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        buttons.add(backButton, BorderLayout.WEST);
        buttons.add(registerButton, BorderLayout.EAST);

        card.add(title);
        card.add(Box.createVerticalStrut(4));
        card.add(formSub);
        card.add(Box.createVerticalStrut(8));
        card.add(modeNote);
        card.add(Box.createVerticalStrut(10));
        card.add(grid);
        card.add(Box.createVerticalStrut(6));
        card.add(errorLabel);
        card.add(Box.createVerticalStrut(8));
        card.add(buttons);
        Dimension pref = card.getPreferredSize();
        card.setPreferredSize(new Dimension(820, pref.height));
        card.setMaximumSize(new Dimension(820, pref.height));

        GridBagConstraints wrap = new GridBagConstraints();
        wrap.insets = new Insets(12, 18, 18, 18);
        wrapper.add(card, wrap);

        JScrollPane scroll = new JScrollPane(wrapper,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UiHelper.BG);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
    }

    private JPanel buildTopBar(MainApp app) {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(0xF4F4F4));
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xBCBCBC)),
                BorderFactory.createEmptyBorder(10, 24, 10, 24)));
        bar.setPreferredSize(new Dimension(0, 64));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        brand.setOpaque(false);
        brand.add(UiHelper.logoLabel(138));
        JSeparator sep = new JSeparator(SwingConstants.VERTICAL);
        sep.setPreferredSize(new Dimension(1, 30));
        sep.setForeground(new Color(0xBCBCBC));
        brand.add(sep);
        JLabel title = new JLabel("BUSINESS NAME REGISTRATION SYSTEM");
        title.setFont(UiHelper.boldFont(15f));
        title.setForeground(UiHelper.TEXT);
        brand.add(title);
        bar.add(brand, BorderLayout.WEST);

        JButton homeButton = UiHelper.secondaryButton("HOME");
        homeButton.setPreferredSize(new Dimension(90, 30));
        homeButton.addActionListener(e -> app.showLogin());
        JButton loginButton = UiHelper.primaryButton("LOG IN");
        loginButton.setPreferredSize(new Dimension(90, 30));
        loginButton.addActionListener(e -> app.showLogin());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(homeButton);
        actions.add(loginButton);
        bar.add(actions, BorderLayout.EAST);
        return bar;
    }

    private static void addSectionLabel(JPanel grid, String text, int x, int y) {
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = x;
        gc.gridy = y;
        gc.gridwidth = 2;
        gc.weightx = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.anchor = GridBagConstraints.WEST;
        gc.insets = new Insets(y == 0 ? 0 : 8, 4, 2, 4);
        JLabel label = new JLabel(text);
        label.setFont(UiHelper.boldFont(11f));
        label.setForeground(new Color(0x333333));
        grid.add(label, gc);
    }

    private static void addField(JPanel grid, JComponent field, int x, int y, double weightx) {
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = x;
        gc.gridy = y;
        gc.weightx = weightx;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.anchor = GridBagConstraints.NORTHWEST;
        gc.insets = new Insets(4, 4, 4, 4);
        grid.add(field, gc);
    }

    private static JPanel fieldBox(String label, JComponent control) {
        JPanel box = UiHelper.labelledField(label, control);
        box.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        return box;
    }

    private static boolean isBlank(JTextField field) {
        return field.getText() == null || field.getText().isBlank();
    }
}
