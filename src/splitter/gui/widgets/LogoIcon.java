package splitter.gui.widgets;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import javax.swing.Icon;

import splitter.gui.Theme;

public class LogoIcon implements Icon {

    private int size;

    public LogoIcon(int size) {
        this.size = size;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        g2.translate(x, y);
        double s = size;
        g2.setColor(Theme.ACCENT);
        g2.fill(new java.awt.geom.RoundRectangle2D.Double(0, 0, s, s, s * 0.32, s * 0.32));
        g2.setColor(new Color(255, 255, 255, 120));
        g2.fill(new java.awt.geom.RoundRectangle2D.Double(s * 0.40, s * 0.40, s * 0.36, s * 0.36, s * 0.12, s * 0.12));
        g2.setColor(Color.WHITE);
        g2.fill(new java.awt.geom.RoundRectangle2D.Double(s * 0.24, s * 0.24, s * 0.36, s * 0.36, s * 0.12, s * 0.12));
        g2.dispose();
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }

    public static List<BufferedImage> windowImages() {
        List<BufferedImage> images = new ArrayList<BufferedImage>();
        int[] sizes = { 16, 20, 24, 32, 40, 48, 64, 128 };
        for (int s : sizes) {
            BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            new LogoIcon(s).paintIcon(null, g, 0, 0);
            g.dispose();
            images.add(img);
        }
        return images;
    }
}
