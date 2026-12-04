package com.salonepos.components;
import javax.swing.*;
public class AppButton extends JButton {
    public AppButton(String text) {
        super(text); setFocusPainted(false); setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        setFont(getFont().deriveFont(java.awt.Font.BOLD, 12f));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
    }
}
