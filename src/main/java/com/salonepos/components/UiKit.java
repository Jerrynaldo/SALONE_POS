package com.salonepos.components;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.util.prefs.Preferences;

/** Shared visual system with a persistent light/dark palette. */
public final class UiKit {
    // Current application palette. Updated before the workspace is rebuilt after a theme change.
    public static Color CANVAS;
    public static Color SURFACE;
    public static Color SURFACE_ALT;
    public static Color TABLE_HEADER;
    public static Color GRID;
    public static Color PRIMARY;
    public static Color PRIMARY_DARK;
    public static Color PRIMARY_SOFT;
    public static Color TEXT;
    public static Color MUTED;
    public static Color BORDER;
    public static Color SUCCESS;
    public static Color WARNING;
    public static Color DANGER;

    // Login remains visually unchanged when the workspace theme is switched.
    public static final Color LOGIN_TEXT = new Color(27, 37, 33);
    public static final Color LOGIN_MUTED = new Color(117, 130, 123);
    public static final Color LOGIN_BORDER = new Color(229, 234, 231);
    public static final Color LOGIN_PRIMARY = new Color(7, 77, 54);

    private static final Preferences PREFS = Preferences.userNodeForPackage(UiKit.class);
    private static boolean darkMode;

    private UiKit() { }

    public static synchronized void initializeTheme() {
        darkMode = PREFS.getBoolean("darkMode", false);
        installLookAndFeel();
        applyPalette();
        installDefaults();
    }

    public static synchronized void toggleTheme() {
        darkMode = !darkMode;
        PREFS.putBoolean("darkMode", darkMode);
        installLookAndFeel();
        applyPalette();
        installDefaults();
    }

    public static synchronized boolean isDarkMode() { return darkMode; }

    private static void installLookAndFeel() {
        try {
            if (darkMode) FlatDarkLaf.setup(); else FlatLightLaf.setup();
        } catch (Exception ex) {
            System.err.println("Could not install " + (darkMode ? "dark" : "light") + " theme: " + ex.getMessage());
        }
    }

    private static void applyPalette() {
        if (darkMode) {
            CANVAS = new Color(20, 27, 23);
            SURFACE = new Color(29, 38, 33);
            SURFACE_ALT = new Color(35, 46, 40);
            TABLE_HEADER = new Color(38, 50, 43);
            GRID = new Color(48, 62, 54);
            PRIMARY = new Color(48, 157, 108);
            PRIMARY_DARK = new Color(31, 118, 79);
            PRIMARY_SOFT = new Color(38, 69, 52);
            TEXT = new Color(232, 240, 235);
            MUTED = new Color(163, 178, 168);
            BORDER = new Color(52, 67, 58);
            SUCCESS = new Color(84, 199, 137);
            WARNING = new Color(235, 181, 91);
            DANGER = new Color(239, 119, 119);
        } else {
            CANVAS = new Color(244, 246, 245);
            SURFACE = Color.WHITE;
            SURFACE_ALT = new Color(247, 249, 247);
            TABLE_HEADER = new Color(249, 250, 249);
            GRID = new Color(240, 242, 240);
            PRIMARY = new Color(7, 77, 54);
            PRIMARY_DARK = new Color(4, 55, 39);
            PRIMARY_SOFT = new Color(229, 241, 235);
            TEXT = new Color(27, 37, 33);
            MUTED = new Color(117, 130, 123);
            BORDER = new Color(229, 234, 231);
            SUCCESS = new Color(28, 151, 91);
            WARNING = new Color(214, 146, 45);
            DANGER = new Color(195, 75, 75);
        }
    }

    public static void installDefaults() {
        UIManager.put("Component.arc", 16);
        UIManager.put("Button.arc", 12);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.trackArc", 999);
        UIManager.put("Table.rowHeight", 42);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.intercellSpacing", new Dimension(0, 1));
        UIManager.put("Table.selectionBackground", PRIMARY_SOFT);
        UIManager.put("Table.selectionForeground", TEXT);
        UIManager.put("Table.background", SURFACE);
        UIManager.put("Table.foreground", TEXT);
        UIManager.put("TableHeader.background", TABLE_HEADER);
        UIManager.put("TableHeader.foreground", MUTED);
        UIManager.put("Panel.background", CANVAS);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("TextField.background", SURFACE);
        UIManager.put("TextField.foreground", TEXT);
        UIManager.put("PasswordField.background", SURFACE);
        UIManager.put("PasswordField.foreground", TEXT);
        UIManager.put("ComboBox.background", SURFACE);
        UIManager.put("ComboBox.foreground", TEXT);
        UIManager.put("CheckBox.background", SURFACE);
        UIManager.put("CheckBox.foreground", TEXT);
        UIManager.put("TabbedPane.showTabSeparators", false);
    }

    public static JPanel card(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(SURFACE);
        panel.setBorder(new CompoundBorder(new LineBorder(BORDER, 1, true), new EmptyBorder(14, 16, 14, 16)));
        return panel;
    }

    public static JPanel transparent() { return transparent(new BorderLayout()); }

    public static JPanel transparent(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    public static JLabel title(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(TEXT);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 25f));
        return label;
    }

    public static JLabel subtitle(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(MUTED);
        label.setFont(label.getFont().deriveFont(Font.PLAIN, 12f));
        return label;
    }

    public static JButton primaryButton(String text) {
        JButton b = new JButton(text);
        b.setFont(b.getFont().deriveFont(Font.BOLD, 12.5f));
        b.setBackground(PRIMARY);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(10, 15, 10, 15));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.putClientProperty("JButton.buttonType", "roundRect");
        return b;
    }

    public static JButton secondaryButton(String text) {
        JButton b = new JButton(text);
        b.setFont(b.getFont().deriveFont(Font.BOLD, 11.5f));
        b.setBackground(SURFACE);
        b.setForeground(TEXT);
        b.setFocusPainted(false);
        b.setBorder(new CompoundBorder(new LineBorder(BORDER, 1, true), new EmptyBorder(9, 12, 9, 12)));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.putClientProperty("JButton.buttonType", "roundRect");
        return b;
    }

    public static void styleField(JTextField field, String placeholder) {
        field.setFont(field.getFont().deriveFont(13f));
        field.setPreferredSize(new Dimension(220, 40));
        field.setBackground(SURFACE);
        field.setForeground(TEXT);
        field.setCaretColor(TEXT);
        field.setBorder(new CompoundBorder(new LineBorder(BORDER, 1, true), new EmptyBorder(8, 12, 8, 12)));
        if (placeholder != null && !placeholder.isBlank()) field.putClientProperty("JTextField.placeholderText", placeholder);
    }

    public static void styleTable(JTable table) {
        table.setRowHeight(36);
        table.setFont(table.getFont().deriveFont(12f));
        table.setForeground(TEXT);
        table.setBackground(SURFACE);
        table.setSelectionBackground(PRIMARY_SOFT);
        table.setSelectionForeground(TEXT);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(GRID);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        JTableHeader h = table.getTableHeader();
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(0, 36));
        h.setFont(h.getFont().deriveFont(Font.BOLD, 10f));
        h.setForeground(MUTED);
        h.setBackground(TABLE_HEADER);
    }

    public static JScrollPane scroll(JComponent component) {
        JScrollPane pane = new JScrollPane(component);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.getViewport().setBackground(SURFACE);
        pane.getVerticalScrollBar().setUnitIncrement(16);
        return pane;
    }

    public static JLabel eyebrow(String text) {
        JLabel label = new JLabel(text.toUpperCase());
        label.setFont(label.getFont().deriveFont(Font.BOLD, 9.5f));
        label.setForeground(MUTED);
        return label;
    }
}
