package splitter.gui.widgets;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.function.Consumer;

import javax.swing.Icon;
import javax.swing.JPopupMenu;

import splitter.gui.Theme;
import splitter.model.ColorTag;

public class ColorMenu {

    public static void show(Component owner, int x, int y, final Consumer<ColorTag> onPick) {
        JPopupMenu menu = new JPopupMenu();
        for (final ColorTag tag : ColorTag.values()) {
            javax.swing.JMenuItem item = ListView.menuItem(tag.getLabel(), null, false, () -> onPick.accept(tag));
            item.setIcon(new Dot(Theme.tagColor(tag)));
            item.setIconTextGap(10);
            menu.add(item);
        }
        menu.show(owner, x, y);
    }

    public static class Dot implements Icon {
        private Color color;

        public Dot(Color color) {
            this.color = color;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            if (color == null) {
                g2.setColor(Theme.FAINT);
                g2.drawOval(x + 1, y + 1, 13, 13);
                g2.drawLine(x + 4, y + 12, x + 12, y + 4);
            } else {
                g2.setColor(color);
                g2.fillOval(x + 1, y + 1, 14, 14);
            }
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 16;
        }

        @Override
        public int getIconHeight() {
            return 16;
        }
    }
}
