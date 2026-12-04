package com.salonepos.components;

import javax.swing.*;
import java.awt.*;

public class StatCard extends JPanel {
    private final JLabel value = new JLabel("—");
    private final JLabel note = new JLabel("Awaiting live data");

    public StatCard(String title, String initial) {
        super(new BorderLayout(5, 6));
        setBackground(UiKit.SURFACE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiKit.BORDER, 1, true),
                BorderFactory.createEmptyBorder(10, 13, 10, 13)));
        JLabel t = new JLabel(title);
        t.setForeground(UiKit.MUTED);
        t.setFont(t.getFont().deriveFont(Font.BOLD, 9.5f));
        value.setText(initial);
        value.setForeground(UiKit.TEXT);
        value.setFont(value.getFont().deriveFont(Font.BOLD, 22f));
        note.setForeground(UiKit.MUTED);
        note.setFont(note.getFont().deriveFont(9f));
        add(t, BorderLayout.NORTH);
        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.add(value);
        center.add(Box.createVerticalStrut(2));
        center.add(note);
        add(center, BorderLayout.CENTER);
        // Let the content decide the height so the title, value and note are never clipped.
        setMinimumSize(new Dimension(130, 82));
    }

    public void setValue(String v) { value.setText(v); }
    public void setNote(String v) { note.setText(v); }
}
