package splitter.gui.widgets;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Line2D;

import javax.swing.Icon;

import splitter.gui.Theme;

public class LineIcon implements Icon {

    public enum Shape {
        USERS, RECEIPT, CHART, ARROWS, PLUS, DOWNLOAD, SPARK, TRASH, CHECK, HOME, WALLET, SUN, MOON, USER, EDIT, CALENDAR, SEARCH, TAG, FOLDER, CLOSE, LEFT, RIGHT, GRIP, LIST, EYE, EYE_OFF, TARGET, PIE, REPEAT, LOCK, MORE, PAUSE, PLAY, COINS
    }

    private Shape shape;
    private int size;
    private Color color;

    public LineIcon(Shape shape, int size, Color color) {
        this.shape = shape;
        this.size = size;
        this.color = color;
    }

    public void setColor(Color color) {
        this.color = color;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        g2.translate(x, y);
        g2.scale(size / 20.0, size / 20.0);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        if (shape == Shape.USERS) {
            g2.draw(new Ellipse2D.Double(5, 3.5, 6.5, 6.5));
            g2.draw(new Arc2D.Double(2, 12, 12.5, 11, 0, 180, Arc2D.OPEN));
            g2.draw(new Arc2D.Double(11.5, 3.5, 5.5, 6.5, -70, 160, Arc2D.OPEN));
            g2.draw(new Line2D.Double(15.5, 12.5, 18, 17.5));
        } else if (shape == Shape.RECEIPT) {
            g2.draw(new RoundRectangle2D.Double(4.5, 2.5, 11, 15, 3, 3));
            g2.draw(new Line2D.Double(7.5, 7, 12.5, 7));
            g2.draw(new Line2D.Double(7.5, 10, 12.5, 10));
            g2.draw(new Line2D.Double(7.5, 13, 10.5, 13));
        } else if (shape == Shape.CHART) {
            g2.draw(new Line2D.Double(4, 17, 4, 10));
            g2.draw(new Line2D.Double(10, 17, 10, 4));
            g2.draw(new Line2D.Double(16, 17, 16, 8));
        } else if (shape == Shape.ARROWS) {
            g2.draw(new Line2D.Double(3, 7, 16, 7));
            g2.draw(path(new double[] { 13, 4, 16, 7, 13, 10 }));
            g2.draw(new Line2D.Double(17, 13, 4, 13));
            g2.draw(path(new double[] { 7, 10, 4, 13, 7, 16 }));
        } else if (shape == Shape.PLUS) {
            g2.draw(new Line2D.Double(10, 4, 10, 16));
            g2.draw(new Line2D.Double(4, 10, 16, 10));
        } else if (shape == Shape.DOWNLOAD) {
            g2.draw(new Line2D.Double(10, 3, 10, 12.5));
            g2.draw(path(new double[] { 6, 9, 10, 13, 14, 9 }));
            g2.draw(path(new double[] { 3.5, 13, 3.5, 16.5, 16.5, 16.5, 16.5, 13 }));
        } else if (shape == Shape.SPARK) {
            Path2D p = new Path2D.Double();
            p.moveTo(10, 2.5);
            p.quadTo(10.6, 9.4, 17.5, 10);
            p.quadTo(10.6, 10.6, 10, 17.5);
            p.quadTo(9.4, 10.6, 2.5, 10);
            p.quadTo(9.4, 9.4, 10, 2.5);
            g2.draw(p);
        } else if (shape == Shape.TRASH) {
            g2.draw(new Line2D.Double(3.5, 5.5, 16.5, 5.5));
            g2.draw(path(new double[] { 8, 5.5, 8, 3, 12, 3, 12, 5.5 }));
            g2.draw(new RoundRectangle2D.Double(5.5, 5.5, 9, 12, 2.5, 2.5));
        } else if (shape == Shape.CHECK) {
            g2.draw(path(new double[] { 4, 10.5, 8, 14.5, 16, 6 }));
        } else if (shape == Shape.HOME) {
            g2.draw(path(new double[] { 3, 9.5, 10, 3.5, 17, 9.5 }));
            g2.draw(path(new double[] { 5, 8, 5, 16.5, 15, 16.5, 15, 8 }));
            g2.draw(path(new double[] { 8.5, 16.5, 8.5, 12, 11.5, 12, 11.5, 16.5 }));
        } else if (shape == Shape.WALLET) {
            g2.draw(new RoundRectangle2D.Double(2.5, 5, 15, 11.5, 3.5, 3.5));
            g2.draw(path(new double[] { 4.5, 5, 13, 2.8, 14, 5 }));
            g2.draw(new RoundRectangle2D.Double(12, 9, 5.5, 4, 2, 2));
        } else if (shape == Shape.SUN) {
            g2.draw(new Ellipse2D.Double(6.5, 6.5, 7, 7));
            for (int i = 0; i < 8; i++) {
                double a = Math.PI / 4 * i;
                g2.draw(new Line2D.Double(10 + Math.cos(a) * 5.8, 10 + Math.sin(a) * 5.8, 10 + Math.cos(a) * 7.8,
                        10 + Math.sin(a) * 7.8));
            }
        } else if (shape == Shape.MOON) {
            Path2D p = new Path2D.Double();
            p.moveTo(14.5, 13.8);
            p.curveTo(9.5, 15, 5.2, 10.6, 6.6, 5.4);
            p.curveTo(3.4, 6.6, 2.6, 11.2, 5, 14);
            p.curveTo(7.6, 17, 12.6, 16.8, 14.5, 13.8);
            g2.draw(p);
        } else if (shape == Shape.USER) {
            g2.draw(new Ellipse2D.Double(6.5, 3, 7, 7));
            g2.draw(new Arc2D.Double(3.5, 11.5, 13, 11, 0, 180, Arc2D.OPEN));
        } else if (shape == Shape.EDIT) {
            g2.draw(path(new double[] { 4, 16, 4.6, 12.6, 13, 4.2, 15.8, 7, 7.4, 15.4, 4, 16 }));
            g2.draw(new Line2D.Double(11.2, 6, 14, 8.8));
        } else if (shape == Shape.CALENDAR) {
            g2.draw(new RoundRectangle2D.Double(3, 4.5, 14, 12.5, 3, 3));
            g2.draw(new Line2D.Double(3, 8.5, 17, 8.5));
            g2.draw(new Line2D.Double(7, 3, 7, 6));
            g2.draw(new Line2D.Double(13, 3, 13, 6));
        } else if (shape == Shape.SEARCH) {
            g2.draw(new Ellipse2D.Double(3.5, 3.5, 9.5, 9.5));
            g2.draw(new Line2D.Double(11.8, 11.8, 16.5, 16.5));
        } else if (shape == Shape.TAG) {
            g2.draw(path(new double[] { 3, 3, 10, 3, 17, 10, 10, 17, 3, 10, 3, 3 }));
            g2.draw(new Ellipse2D.Double(6, 6, 2.2, 2.2));
        } else if (shape == Shape.FOLDER) {
            g2.draw(path(new double[] { 2.5, 15.5, 2.5, 4.5, 7.5, 4.5, 9.5, 6.5, 17.5, 6.5, 17.5, 15.5, 2.5, 15.5 }));
        } else if (shape == Shape.CLOSE) {
            g2.draw(new Line2D.Double(5, 5, 15, 15));
            g2.draw(new Line2D.Double(15, 5, 5, 15));
        } else if (shape == Shape.LEFT) {
            g2.draw(path(new double[] { 12.5, 4.5, 7, 10, 12.5, 15.5 }));
        } else if (shape == Shape.RIGHT) {
            g2.draw(path(new double[] { 7.5, 4.5, 13, 10, 7.5, 15.5 }));
        } else if (shape == Shape.GRIP) {
            for (int r = 0; r < 3; r++) {
                g2.fill(new Ellipse2D.Double(6.2, 4.2 + r * 5, 2.4, 2.4));
                g2.fill(new Ellipse2D.Double(11.4, 4.2 + r * 5, 2.4, 2.4));
            }
        } else if (shape == Shape.LIST) {
            g2.draw(new Line2D.Double(7, 5.5, 16.5, 5.5));
            g2.draw(new Line2D.Double(7, 10, 16.5, 10));
            g2.draw(new Line2D.Double(7, 14.5, 16.5, 14.5));
            g2.fill(new Ellipse2D.Double(3, 4.5, 2, 2));
            g2.fill(new Ellipse2D.Double(3, 9, 2, 2));
            g2.fill(new Ellipse2D.Double(3, 13.5, 2, 2));
        } else if (shape == Shape.EYE || shape == Shape.EYE_OFF) {
            Path2D p = new Path2D.Double();
            p.moveTo(2, 10);
            p.curveTo(5, 4.5, 15, 4.5, 18, 10);
            p.curveTo(15, 15.5, 5, 15.5, 2, 10);
            g2.draw(p);
            g2.draw(new Ellipse2D.Double(7.5, 7.5, 5, 5));
            if (shape == Shape.EYE_OFF) {
                g2.draw(new Line2D.Double(3.5, 3.5, 16.5, 16.5));
            }
        } else if (shape == Shape.TARGET) {
            g2.draw(new Ellipse2D.Double(2.5, 2.5, 15, 15));
            g2.draw(new Ellipse2D.Double(6, 6, 8, 8));
            g2.fill(new Ellipse2D.Double(8.6, 8.6, 2.8, 2.8));
        } else if (shape == Shape.PIE) {
            g2.draw(new Arc2D.Double(2.5, 3, 14, 14, 90, 270, Arc2D.PIE));
            g2.draw(new Arc2D.Double(4, 1.5, 14, 14, 0, 90, Arc2D.PIE));
        } else if (shape == Shape.REPEAT) {
            g2.draw(new Arc2D.Double(3.5, 3.5, 13, 13, 30, 250, Arc2D.OPEN));
            g2.draw(path(new double[] { 15.2, 2.8, 15.6, 6.6, 11.9, 6.9 }));
        } else if (shape == Shape.LOCK) {
            g2.draw(new RoundRectangle2D.Double(4, 9, 12, 8.5, 3, 3));
            g2.draw(new Arc2D.Double(6.5, 3, 7, 9, 0, 180, Arc2D.OPEN));
            g2.draw(new Line2D.Double(6.5, 7.5, 6.5, 9));
            g2.draw(new Line2D.Double(13.5, 7.5, 13.5, 9));
        } else if (shape == Shape.MORE) {
            g2.fill(new Ellipse2D.Double(3.4, 8.8, 2.6, 2.6));
            g2.fill(new Ellipse2D.Double(8.7, 8.8, 2.6, 2.6));
            g2.fill(new Ellipse2D.Double(14, 8.8, 2.6, 2.6));
        } else if (shape == Shape.PAUSE) {
            g2.draw(new Line2D.Double(7.5, 5, 7.5, 15));
            g2.draw(new Line2D.Double(12.5, 5, 12.5, 15));
        } else if (shape == Shape.PLAY) {
            g2.draw(path(new double[] { 6.5, 4.5, 15.5, 10, 6.5, 15.5, 6.5, 4.5 }));
        } else if (shape == Shape.COINS) {
            g2.draw(new Ellipse2D.Double(2.5, 3, 10, 4.5));
            g2.draw(path(new double[] { 2.5, 5.3, 2.5, 9.5 }));
            g2.draw(path(new double[] { 12.5, 5.3, 12.5, 7.5 }));
            g2.draw(new Arc2D.Double(2.5, 7.3, 10, 4.5, 180, 180, Arc2D.OPEN));
            g2.draw(new Ellipse2D.Double(7.5, 9.5, 10, 4.5));
            g2.draw(path(new double[] { 7.5, 11.8, 7.5, 15 }));
            g2.draw(path(new double[] { 17.5, 11.8, 17.5, 15 }));
            g2.draw(new Arc2D.Double(7.5, 12.8, 10, 4.5, 180, 180, Arc2D.OPEN));
        }
        g2.dispose();
    }

    private Path2D path(double[] pts) {
        Path2D p = new Path2D.Double();
        p.moveTo(pts[0], pts[1]);
        for (int i = 2; i < pts.length; i += 2) {
            p.lineTo(pts[i], pts[i + 1]);
        }
        return p;
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }
}
