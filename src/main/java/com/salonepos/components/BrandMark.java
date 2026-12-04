package com.salonepos.components;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

public final class BrandMark extends JComponent {
    private final int size;
    public BrandMark(int size) { this.size = size; setPreferredSize(new Dimension(size, size)); setMinimumSize(getPreferredSize()); }
    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(UiKit.PRIMARY); g.fill(new RoundRectangle2D.Float(1, 1, size - 2, size - 2, size * .28f, size * .28f));
        g.setColor(new Color(255,255,255,235));
        g.setFont(new Font("Serif", Font.BOLD | Font.ITALIC, Math.max(18, size / 2)));
        FontMetrics fm = g.getFontMetrics(); String mark = "S";
        g.drawString(mark, (size - fm.stringWidth(mark)) / 2, (size - fm.getHeight()) / 2 + fm.getAscent());
        g.dispose();
    }
}
