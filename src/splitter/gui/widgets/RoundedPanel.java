package splitter.gui.widgets;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;

import javax.swing.JPanel;

import splitter.gui.Theme;

public class RoundedPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private int radius;
    private Color fill;
    private Color line;

    public RoundedPanel(LayoutManager layout, Color fill, Color line, int radius) {
        super(layout);
        this.fill = fill;
        this.line = line;
        this.radius = radius;
        setOpaque(false);
    }

    public RoundedPanel(LayoutManager layout) {
        this(layout, Theme.SURFACE, Theme.BORDER, 16);
    }

    public void setFill(Color fill) {
        this.fill = fill;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
        if (line != null) {
            g2.setColor(line);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
