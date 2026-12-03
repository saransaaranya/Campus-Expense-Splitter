package splitter.gui.widgets;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComponent;

import splitter.gui.Theme;

public class DonutChart extends JComponent {
    private static final long serialVersionUID = 1L;

    public static class Slice {
        public final String label;
        public final double value;
        public final Color color;

        public Slice(String label, double value, Color color) {
            this.label = label;
            this.value = value;
            this.color = color;
        }
    }

    private List<Slice> slices = new ArrayList<Slice>();
    private String centerTop = "";
    private String centerBottom = "";

    public void setData(List<Slice> slices, String centerTop, String centerBottom) {
        this.slices = slices;
        this.centerTop = centerTop;
        this.centerBottom = centerBottom;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(200, 200);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        int size = Math.min(getWidth(), getHeight()) - 8;
        int x = (getWidth() - size) / 2;
        int y = (getHeight() - size) / 2;
        float thick = size * 0.17f;
        double total = 0;
        for (Slice s : slices) {
            total += s.value;
        }
        g2.setStroke(new BasicStroke(thick, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        double inset = thick / 2;
        Arc2D.Double arc = new Arc2D.Double();
        if (total <= 0) {
            g2.setColor(Theme.SURFACE_3);
            arc.setArc(x + inset, y + inset, size - thick, size - thick, 0, 360, Arc2D.OPEN);
            g2.draw(arc);
        } else {
            double start = 90;
            for (Slice s : slices) {
                double extent = -360 * s.value / total;
                g2.setColor(s.color);
                double gap = slices.size() > 1 ? Math.min(1.6, Math.abs(extent) / 3) : 0;
                arc.setArc(x + inset, y + inset, size - thick, size - thick, start - gap / 2, extent + gap, Arc2D.OPEN);
                g2.draw(arc);
                start += extent;
            }
        }
        g2.setFont(Theme.bold(Math.max(14f, size * 0.1f)));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(Theme.TEXT);
        g2.drawString(centerTop, getWidth() / 2 - fm.stringWidth(centerTop) / 2, getHeight() / 2 + 2);
        g2.setFont(Theme.regular(12));
        fm = g2.getFontMetrics();
        g2.setColor(Theme.MUTED);
        g2.drawString(centerBottom, getWidth() / 2 - fm.stringWidth(centerBottom) / 2, getHeight() / 2 + 22);
        g2.dispose();
    }
}
