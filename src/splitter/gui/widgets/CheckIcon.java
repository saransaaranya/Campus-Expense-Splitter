package splitter.gui.widgets;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.Icon;

import splitter.gui.Theme;

public class CheckIcon implements Icon {

    private boolean checked;

    public CheckIcon(boolean checked) {
        this.checked = checked;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        if (checked) {
            g2.setColor(Theme.ACCENT);
            g2.fillRoundRect(x, y, 18, 18, 6, 6);
            g2.setColor(Theme.isDark() ? Theme.BG : Color.WHITE);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 5, y + 9, x + 8, y + 12);
            g2.drawLine(x + 8, y + 12, x + 13, y + 6);
        } else {
            g2.setColor(Theme.INPUT);
            g2.fillRoundRect(x, y, 18, 18, 6, 6);
            g2.setColor(Theme.INPUT_BORDER);
            g2.drawRoundRect(x, y, 17, 17, 6, 6);
        }
        g2.dispose();
    }

    @Override
    public int getIconWidth() {
        return 18;
    }

    @Override
    public int getIconHeight() {
        return 18;
    }
}
