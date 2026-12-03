package splitter.gui.widgets;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;

import javax.swing.JPanel;

import splitter.gui.Theme;

public class BackdropPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private boolean sidebar;

    public BackdropPanel(LayoutManager layout, boolean sidebar) {
        super(layout);
        this.sidebar = sidebar;
        setOpaque(true);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        int w = getWidth();
        int h = getHeight();
        g2.setColor(sidebar ? Theme.SIDEBAR : Theme.BG);
        g2.fillRect(0, 0, w, h);
        if (sidebar) {
            glow(g2, -40, h + 40, 300, Theme.ACCENT, Theme.isDark() ? 0.16f : 0.14f);
            rings(g2, -30, h + 30, 4, 70, 46, Theme.ACCENT, Theme.isDark() ? 34 : 30);
        } else {
            glow(g2, w + 60, -80, 620, Theme.ACCENT, Theme.isDark() ? 0.15f : 0.17f);
            glow(g2, w * 0.35f, h + 160, 560, Theme.AMBER, Theme.isDark() ? 0.08f : 0.09f);
            rings(g2, w + 40, -40, 6, 130, 52, Theme.ACCENT, Theme.isDark() ? 26 : 30);
        }
        g2.dispose();
    }

    static void glow(Graphics2D g2, float cx, float cy, float r, Color c, float strength) {
        Color inner = new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.round(255 * strength));
        Color outer = new Color(c.getRed(), c.getGreen(), c.getBlue(), 0);
        g2.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy), r, new float[] { 0f, 1f },
                new Color[] { inner, outer }, MultipleGradientPaint.CycleMethod.NO_CYCLE));
        g2.fillOval(Math.round(cx - r), Math.round(cy - r), Math.round(r * 2), Math.round(r * 2));
    }

    static void rings(Graphics2D g2, int cx, int cy, int count, int first, int step, Color c, int alpha) {
        g2.setStroke(new BasicStroke(1.1f));
        for (int i = 0; i < count; i++) {
            int r = first + i * step;
            int a = Math.max(6, alpha - i * 4);
            g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), a));
            g2.drawOval(cx - r, cy - r, r * 2, r * 2);
        }
    }
}
