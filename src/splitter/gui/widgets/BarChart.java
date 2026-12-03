package splitter.gui.widgets;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComponent;

import splitter.gui.Theme;

public class BarChart extends JComponent {
    private static final long serialVersionUID = 1L;

    private List<String> labels = new ArrayList<String>();
    private List<double[]> values = new ArrayList<double[]>();
    private Color[] colors = new Color[0];
    private String[] names = new String[0];
    private int highlight = -1;

    public void setData(List<String> labels, List<double[]> values, String[] names, Color[] colors, int highlight) {
        this.labels = labels;
        this.values = values;
        this.names = names;
        this.colors = colors;
        this.highlight = highlight;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(400, 220);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        int w = getWidth();
        int h = getHeight();
        int left = 56;
        int bottom = 30;
        int top = 30;
        int plotH = h - top - bottom;
        double max = 0;
        for (double[] v : values) {
            for (double d : v) {
                max = Math.max(max, d);
            }
        }
        double step = niceStep(max / 4);
        double ceiling = Math.max(step * 4, step * Math.ceil(max / step));
        g2.setFont(Theme.regular(11.5f));
        FontMetrics fm = g2.getFontMetrics();
        int lines = (int) Math.round(ceiling / step);
        for (int i = 0; i <= lines; i++) {
            int y = top + plotH - (int) Math.round(plotH * i / (double) lines);
            g2.setColor(i == 0 ? Theme.BORDER : Theme.DIVIDER);
            g2.drawLine(left, y, w - 10, y);
            String t = Theme.plain(step * i);
            g2.setColor(Theme.FAINT);
            g2.drawString(t, left - 10 - fm.stringWidth(t), y + fm.getAscent() / 2 - 1);
        }
        int n = Math.max(1, labels.size());
        double slot = (w - left - 10) / (double) n;
        int series = colors.length;
        double barW = Math.min(22, slot * 0.7 / Math.max(1, series));
        for (int i = 0; i < labels.size(); i++) {
            double cx = left + slot * i + slot / 2;
            double startX = cx - barW * series / 2 - (series - 1) * 2;
            for (int s = 0; s < series; s++) {
                double v = values.get(i)[s];
                int bh = ceiling <= 0 ? 0 : (int) Math.round(plotH * v / ceiling);
                int bx = (int) Math.round(startX + s * (barW + 4));
                Color c = colors[s];
                if (highlight >= 0 && i != highlight) {
                    c = Theme.mix(c, Theme.SURFACE, 0.55);
                }
                g2.setColor(c);
                if (bh > 0) {
                    g2.fillRoundRect(bx, top + plotH - bh, (int) Math.round(barW), bh + 4, 6, 6);
                    g2.setColor(Theme.SURFACE);
                    g2.fillRect(bx, top + plotH, (int) Math.round(barW) + 1, 5);
                }
            }
            String label = labels.get(i);
            g2.setColor(i == highlight ? Theme.TEXT : Theme.MUTED);
            g2.setFont(i == highlight ? Theme.semibold(12) : Theme.regular(12));
            FontMetrics lm = g2.getFontMetrics();
            g2.drawString(label, (int) Math.round(cx - lm.stringWidth(label) / 2.0), h - 8);
        }
        g2.setFont(Theme.medium(12));
        fm = g2.getFontMetrics();
        int lx = w - 10;
        for (int s = names.length - 1; s >= 0; s--) {
            int tw = fm.stringWidth(names[s]);
            lx -= tw;
            g2.setColor(Theme.MUTED);
            g2.drawString(names[s], lx, 14);
            lx -= 16;
            g2.setColor(colors[s]);
            g2.fillRoundRect(lx, 5, 10, 10, 4, 4);
            lx -= 14;
        }
        g2.dispose();
    }

    private static double niceStep(double raw) {
        if (raw <= 0) {
            return 25;
        }
        double mag = Math.pow(10, Math.floor(Math.log10(raw)));
        double r = raw / mag;
        double nice = r <= 1 ? 1 : r <= 2 ? 2 : r <= 2.5 ? 2.5 : r <= 5 ? 5 : 10;
        return nice * mag;
    }
}
