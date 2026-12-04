package com.salonepos.components;

import javax.swing.*;
import java.awt.*;

/** Small one-shot fade-in for page transitions. */
public final class FadePanel extends JPanel {
    private float alpha = 0f;
    public FadePanel() { super(new BorderLayout()); setOpaque(false); }
    public void animateIn() {
        alpha = 0f;
        Timer timer = new Timer(16, null);
        timer.addActionListener(e -> {
            alpha = Math.min(1f, alpha + .12f);
            repaint();
            if (alpha >= 1f) timer.stop();
        });
        timer.start();
    }
    @Override protected void paintChildren(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setComposite(AlphaComposite.SrcOver.derive(alpha));
        super.paintChildren(g);
        g.dispose();
    }
}
