package com.salonepos.components;

import javax.swing.*;
import java.awt.*;

public abstract class BasePanel extends JPanel {
    protected BasePanel() {
        setLayout(new BorderLayout(18, 18));
        setBackground(UiKit.CANVAS);
        setBorder(BorderFactory.createEmptyBorder(24, 26, 26, 26));
    }
    public abstract String pageTitle();
    protected JLabel heading(String text) { return UiKit.title(text); }
    protected JPanel pageHeading(String title, String subtitle) {
        JPanel p = UiKit.transparent(new BorderLayout(4, 4));
        JPanel copy = UiKit.transparent(); copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));
        copy.add(UiKit.title(title)); copy.add(Box.createVerticalStrut(5)); copy.add(UiKit.subtitle(subtitle));
        p.add(copy, BorderLayout.WEST); return p;
    }
}
