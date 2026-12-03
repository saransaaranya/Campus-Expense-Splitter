package splitter.gui.widgets;

import java.awt.Color;
import java.awt.Component;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.Icon;

import splitter.gui.Theme;
import splitter.model.Person;

public class AvatarIcon implements Icon {

    private static final int[] LIGHT = { 0x557A64, 0x46698A, 0xA16C1F, 0xA45B44, 0x6E7B3C, 0x66707E };
    private static final int[] DARK = { 0x93B9A0, 0x8DB0D3, 0xDDAE66, 0xD3937A, 0xB5C27C, 0xA9B0BB };

    private String initials;
    private int index;
    private boolean self;
    private int size;

    public AvatarIcon(String seed, String name, boolean self, int size) {
        this.size = size;
        this.self = self;
        int mixed = seed.hashCode() * 0xC2B2AE35;
        this.index = (mixed >>> 20) % LIGHT.length;
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty()) {
            initials = "";
        } else {
            String[] parts = trimmed.split("\\s+");
            String text = parts[0].substring(0, 1);
            if (parts.length > 1) {
                text += parts[parts.length - 1].substring(0, 1);
            }
            initials = text.toUpperCase();
        }
    }

    public AvatarIcon(Person p, int size) {
        this(p.getId(), p.getName(), p.isSelf(), size);
    }

    public AvatarIcon(String name, int size) {
        this(name, name, false, size);
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        Color color = self ? Theme.ACCENT : new Color(Theme.isDark() ? DARK[index] : LIGHT[index]);
        if (self) {
            g2.setColor(color);
            g2.fillOval(x, y, size, size);
        } else {
            g2.setColor(Theme.mix(color, Theme.SURFACE, Theme.isDark() ? 0.26 : 0.18));
            g2.fillOval(x, y, size, size);
        }
        Color ink = self ? Theme.INK_TEXT : color;
        if (initials.isEmpty()) {
            new LineIcon(LineIcon.Shape.USER, (int) (size * 0.6), ink).paintIcon(c, g2, x + (int) (size * 0.2),
                    y + (int) (size * 0.2));
        } else {
            g2.setColor(ink);
            g2.setFont(Theme.semibold(size * 0.4f));
            FontMetrics fm = g2.getFontMetrics();
            int tx = x + (size - fm.stringWidth(initials)) / 2;
            int ty = y + (size - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(initials, tx, ty);
        }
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
}
