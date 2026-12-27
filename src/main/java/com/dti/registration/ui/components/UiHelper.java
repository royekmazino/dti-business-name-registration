package com.dti.registration.ui.components;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.border.TitledBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.Locale;
import javax.swing.ImageIcon;

/**
 * Shared helpers for the Swing UI: money formatting, classic dialogs, form
 * controls, etched panels, and the common table setup. Keeping these in one
 * place keeps every screen visually consistent.
 */
public final class UiHelper {

    public static final Color BG = new Color(0xEEEEEE);
    public static final Color TEXT = new Color(0x111111);
    public static final Color MUTED = new Color(0x555555);
    public static final Color ACCENT = new Color(0x0B5FA5);
    public static final Color SUCCESS = new Color(0x1E7D32);
    public static final Color WARNING = new Color(0x8A5A00);
    public static final Color ERROR = new Color(0xB3261E);
    private static final Color FIELD_BORDER = new Color(0x7F9DB9);
    private static final Color FIELD_BG = new Color(0xF8F8F8);

    private UiHelper() {
    }

    // ----- Fonts / formatting -----

    public static Font baseFont() {
        Font font = UIManager.getFont("Label.font");
        return font != null ? font : new Font("Tahoma", Font.PLAIN, 12);
    }

    public static Font boldFont() {
        return baseFont().deriveFont(Font.BOLD);
    }

    public static Font boldFont(float size) {
        return baseFont().deriveFont(Font.BOLD, size);
    }

    public static String money(double amount) {
        return String.format(Locale.US, "PHP %,.2f", amount);
    }

    public static String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\n", "<br>");
    }

    // ----- Dialogs -----

    public static void showError(String title, String message) {
        JOptionPane.showMessageDialog(null, message, title, JOptionPane.ERROR_MESSAGE);
    }

    public static void showInfo(String title, String message) {
        JOptionPane.showMessageDialog(null, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirm(String title, String message) {
        return JOptionPane.showConfirmDialog(null, message, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE) == JOptionPane.OK_OPTION;
    }

    // ----- Inputs -----

    public static JTextField textField(String prompt) {
        JTextField field = new PlaceholderTextField(prompt);
        field.setFont(baseFont());
        field.setMargin(new Insets(3, 6, 3, 6));
        field.setPreferredSize(new Dimension(180, 28));
        return field;
    }

    public static JPasswordField passwordField(String prompt) {
        JPasswordField field = new PlaceholderPasswordField(prompt);
        field.setFont(baseFont());
        field.setMargin(new Insets(3, 6, 3, 6));
        field.setPreferredSize(new Dimension(180, 28));
        return field;
    }

    public static JTextArea textArea(String prompt) {
        PlaceholderTextArea area = new PlaceholderTextArea(prompt);
        area.setFont(baseFont());
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setRows(3);
        area.setColumns(20);
        area.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(FIELD_BORDER),
                BorderFactory.createEmptyBorder(4, 6, 4, 6)));
        area.setPreferredSize(new Dimension(220, 64));
        return area;
    }

    /** Label above a control, with consistent spacing. */
    public static JPanel labelledField(String labelText, JComponent control) {
        JLabel label = new JLabel(labelText);
        label.setFont(boldFont());
        label.setForeground(new Color(0x333333));
        JPanel box = new JPanel(new BorderLayout(0, 4));
        box.setOpaque(false);
        box.add(label, BorderLayout.NORTH);
        box.add(control, BorderLayout.CENTER);
        box.setAlignmentX(Component.LEFT_ALIGNMENT);
        limitHeight(box);
        return box;
    }

    /** Keeps a component at its preferred height inside a vertical BoxLayout card. */
    public static void limitHeight(JComponent component) {
        Dimension pref = component.getPreferredSize();
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE, pref.height));
    }

    /** Read-only display of a value (used for owner/business summaries). */
    public static JPanel readonlyField(String labelText, String value) {
        return labelledField(labelText, wrapText(value));
    }

    /** Compact label-on-left, value-on-right row for detail and account panels. */
    public static JPanel detailRow(String labelText, String value) {
        JLabel label = new JLabel(labelText);
        label.setFont(baseFont());
        label.setForeground(MUTED);
        label.setPreferredSize(new Dimension(96, 20));
        label.setVerticalAlignment(SwingConstants.TOP);

        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.add(label, BorderLayout.WEST);
        row.add(wrapText(value), BorderLayout.CENTER);
        row.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        limitHeight(row);
        return row;
    }

    /** Label on the left, amount on the right. {@code total} emphasises the last row. */
    public static JPanel amountRow(String labelText, String value, boolean total) {
        JLabel label = new JLabel(labelText);
        label.setFont(total ? boldFont() : baseFont());
        label.setForeground(total ? TEXT : MUTED);
        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(total ? boldFont() : baseFont());
        valueLabel.setForeground(TEXT);

        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setBackground(total ? new Color(0xE2E9F1) : BG);
        row.setOpaque(total);
        row.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        row.add(label, BorderLayout.WEST);
        row.add(valueLabel, BorderLayout.EAST);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, total ? 32 : 28));
        return row;
    }

    /** A non-editable, wrapping text value drawn as a plain label. */
    public static JTextArea wrapText(String value) {
        return wrapText(value, baseFont(), TEXT);
    }

    public static JTextArea wrapText(String value, Font font, Color color) {
        String shown = value == null || value.isBlank() ? "-" : value;
        JTextArea area = new JTextArea(shown);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setBorder(null);
        area.setFocusable(false);
        area.setFont(font);
        area.setForeground(color);
        area.setColumns(18);
        // Reserve enough rows so BoxLayout cards never clip wrapped values.
        int longestLine = 0;
        for (String line : shown.split("\n")) {
            longestLine = Math.max(longestLine, line.length());
        }
        area.setRows(Math.max(1, (int) Math.ceil(longestLine / 26.0)));
        return area;
    }

    /** A read-only white/light field styled like a classic Swing form field. */
    public static JTextArea readOnlyField(String value) {
        return readOnlyArea(value, TEXT, FIELD_BG, FIELD_BORDER);
    }

    public static JTextArea readOnlyField(String value, boolean reject) {
        return reject
                ? readOnlyArea(value, new Color(0xA80000), new Color(0xFFF8F8), new Color(0xB77A7A))
                : readOnlyField(value);
    }

    public static JTextArea readOnlyArea(String value, Color fg, Color bg, Color borderColor) {
        String shown = value == null || value.isBlank() ? "-" : value;
        int rows = Math.max(1, (int) Math.ceil(shown.length() / 34.0));
        JTextArea area = new JTextArea(shown);
        area.setEditable(false);
        area.setFocusable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setRows(rows);
        area.setColumns(12);
        area.setFont(baseFont());
        area.setForeground(fg);
        area.setBackground(bg);
        area.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor),
                BorderFactory.createEmptyBorder(4, 6, 4, 6)));
        return area;
    }

    // ----- Buttons -----

    public static JButton primaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(boldFont());
        button.setFocusPainted(false);
        button.setPreferredSize(new Dimension(140, 30));
        return button;
    }

    public static JButton secondaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(boldFont());
        button.setFocusPainted(false);
        button.setPreferredSize(new Dimension(140, 30));
        return button;
    }

    public static JButton dangerButton(String text) {
        JButton button = new JButton(text);
        button.setFont(boldFont());
        button.setFocusPainted(false);
        button.setPreferredSize(new Dimension(140, 30));
        return button;
    }

    /** A section heading inside a panel. */
    public static JLabel cardTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(boldFont());
        label.setForeground(TEXT);
        return label;
    }

    /**
     * A classic etched Swing panel with 12px padding and vertical content.
     * Callers can add more rows later with {@link #addRow(JPanel, Component)}.
     */
    public static JPanel card(Component... children) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(BG);
        card.setBorder(etchedBorder());
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (int i = 0; i < children.length; i++) {
            addRow(card, children[i]);
            if (i < children.length - 1) {
                card.add(Box.createVerticalStrut(10));
            }
        }
        return card;
    }

    /** Adds a full-width row to a vertical card panel. */
    public static void addRow(JPanel card, Component child) {
        if (child instanceof JComponent jc) {
            jc.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        card.add(child);
    }

    public static Border etchedBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x9E9E9E)),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createEmptyBorder(1, 1, 1, 1),
                        BorderFactory.createCompoundBorder(
                                BorderFactory.createLineBorder(Color.WHITE),
                                BorderFactory.createEmptyBorder(11, 11, 11, 11))));
    }

    public static JPanel titledPanel(String title) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(0x9E9E9E)), title));
        return panel;
    }

    public static TitledBorder titledBorder(String title) {
        TitledBorder border = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(0x9E9E9E)), title);
        border.setTitleFont(boldFont(11f));
        border.setTitleColor(TEXT);
        return border;
    }

    /** Standard page heading block: bold uppercase title + optional gray subtitle. */
    public static JPanel pageHeader(String title, String subtitle) {
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        header.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel titleLabel = new JLabel(title.toUpperCase(Locale.ROOT));
        titleLabel.setFont(boldFont(20f));
        titleLabel.setForeground(TEXT);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(titleLabel);

        if (subtitle != null && !subtitle.isBlank()) {
            JLabel subtitleLabel = new JLabel(subtitle);
            subtitleLabel.setFont(baseFont());
            subtitleLabel.setForeground(MUTED);
            subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            subtitleLabel.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
            header.add(subtitleLabel);
        }
        return header;
    }

    /**
     * The official DTI logo on a plain JLabel (scales smoothly to the width).
     */
    public static JLabel logoLabel(int width) {
        java.net.URL url = UiHelper.class.getResource("/images/dti-logo.png");
        if (url == null) {
            JLabel fallback = new JLabel("DTI");
            fallback.setFont(boldFont(20f));
            fallback.setForeground(new Color(0x083A6B));
            return fallback;
        }
        ImageIcon original = new ImageIcon(url);
        Image image = original.getImage();
        int sourceWidth = image.getWidth(null);
        if (sourceWidth <= 0) {
            return new JLabel("DTI");
        }
        int height = Math.max(1, (int) Math.round(image.getHeight(null) * (width / (double) sourceWidth)));
        Image scaled = image.getScaledInstance(width, height, Image.SCALE_SMOOTH);
        return new JLabel(new ImageIcon(scaled));
    }

    /** Simple dark person silhouette as an Icon for the top user bar. */
    public static ImageIcon userIconIcon(int size) {
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(
                size, size, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double scale = size / 24.0;
        g2.setColor(new Color(0x222222));
        g2.fillOval((int) Math.round(8 * scale), (int) Math.round(2 * scale),
                (int) Math.round(8 * scale), (int) Math.round(8 * scale));
        g2.fillRoundRect((int) Math.round(4 * scale), (int) Math.round(11 * scale),
                (int) Math.round(16 * scale), (int) Math.round(10 * scale),
                (int) Math.round(8 * scale), (int) Math.round(8 * scale));
        g2.dispose();
        return new ImageIcon(image);
    }

    /** Simple dark person silhouette used in the top user bar. */
    public static JComponent userIcon() {
        JComponent icon = new JComponent() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(24, 24);
            }

            @Override
            public Dimension getMaximumSize() {
                return new Dimension(24, 24);
            }

            @Override
            public Dimension getMinimumSize() {
                return new Dimension(24, 24);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0x222222));
                g2.fillOval(8, 2, 8, 8);
                g2.fillRoundRect(4, 11, 16, 10, 8, 8);
                g2.dispose();
            }
        };
        icon.setOpaque(false);
        return icon;
    }

    // ----- Common table setup -----

    public static void styleTable(JTable table) {
        table.setRowHeight(26);
        table.setShowGrid(true);
        table.setGridColor(new Color(0xC9C9C9));
        table.setIntercellSpacing(new Dimension(1, 1));
        table.setSelectionBackground(new Color(0xB8CFE5));
        table.setSelectionForeground(TEXT);
        table.setBackground(Color.WHITE);
        table.setForeground(TEXT);
        table.setFont(baseFont());
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setFont(boldFont());
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
    }

    /** A white table area with the classic etched border. */
    public static JPanel tablePanel(JTable table) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(etchedBorder());
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    // ----- Document events -----

    public static void onTextChange(JTextComponent field, Runnable action) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                action.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                action.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                action.run();
            }
        });
    }

    // ----- Scrollable wrapper used by scrollable content views -----

    /**
     * Makes a page fill the viewport height when its content is short, and
     * scroll vertically when the window is smaller than its content.
     */
    public static class ScrollablePanel extends JPanel implements Scrollable {

        public ScrollablePanel() {
            super(new BorderLayout());
            setBackground(BG);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(32, visibleRect.height - 32);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            Container parent = getParent();
            return parent instanceof JViewport viewport && viewport.getHeight() > getPreferredSize().height;
        }
    }

    // ----- Placeholder-aware fields -----

    private static void paintHint(JComponent component, Graphics g, String hint, boolean empty) {
        if (hint == null || hint.isEmpty() || !empty) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(new Color(0x777777));
        g2.setFont(component.getFont());
        Insets insets = component.getInsets();
        FontMetrics fm = g2.getFontMetrics();
        int y;
        if (component instanceof JTextArea) {
            y = insets.top + fm.getAscent();
        } else {
            y = insets.top + (component.getHeight() - insets.top - insets.bottom - fm.getHeight()) / 2 + fm.getAscent();
        }
        g2.drawString(hint, insets.left, y);
        g2.dispose();
    }

    private static void repaintOnFocus(JComponent component) {
        component.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                component.repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                component.repaint();
            }
        });
    }

    private static class PlaceholderTextField extends JTextField {
        private final String hint;

        PlaceholderTextField(String hint) {
            this.hint = hint;
            setToolTipText(hint);
            repaintOnFocus(this);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            paintHint(this, g, hint, getText() == null || getText().isEmpty());
        }
    }

    private static class PlaceholderPasswordField extends JPasswordField {
        private final String hint;

        PlaceholderPasswordField(String hint) {
            this.hint = hint;
            setToolTipText(hint);
            repaintOnFocus(this);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            paintHint(this, g, hint, getPassword() == null || getPassword().length == 0);
        }
    }

    private static class PlaceholderTextArea extends JTextArea {
        private final String hint;

        PlaceholderTextArea(String hint) {
            this.hint = hint;
            setToolTipText(hint);
            repaintOnFocus(this);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            paintHint(this, g, hint, getText() == null || getText().isEmpty());
        }
    }
}
