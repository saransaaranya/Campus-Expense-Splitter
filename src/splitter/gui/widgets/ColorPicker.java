package splitter.gui.widgets;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.JComponent;

import splitter.gui.Theme;
import splitter.model.ColorTag;

public class ColorPicker extends JComponent {
    private static final long serialVersionUID = 1L;
    private static final int SIZE = 26;
    private static final int GAP = 10;

    private ColorTag selected;

    public ColorPicker(ColorTag initial) {
        this.selected = initial == null ? ColorTag.NONE : initial;
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int i = e.getX() / (SIZE + GAP);
                if (i >= 0 && i < ColorTag.values().length) {
                    selected = ColorTag.values()[i];
                    repaint();
                }
            }
        });
        StringBuilder tip = new StringBuilder();
        for (ColorTag t : ColorTag.values()) {
            tip.append(tip.length() == 0 ? "" : ", ").append(t.getLabel());
        }
        setToolTipText(tip.toString());
    }

    public ColorTag getSelected() {
        return selected;
    }

    @Override
    public Dimension getPreferredSize() {
        int n = ColorTag.values().length;
        return new Dimension(n * SIZE + (n - 1) * GAP + 4, SIZE + 6);
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        int x = 2;
        for (ColorTag t : ColorTag.values()) {
            Color c = Theme.tagColor(t);
            int y = 3;
            if (c == null) {
                g2.setColor(Theme.INPUT);
                g2.fillOval(x, y, SIZE, SIZE);
                g2.setColor(Theme.INPUT_BORDER);
                g2.drawOval(x, y, SIZE - 1, SIZE - 1);
                g2.drawLine(x + 7, y + SIZE - 7, x + SIZE - 7, y + 7);
            } else {
                g2.setColor(c);
                g2.fillOval(x, y, SIZE, SIZE);
            }
            if (t == selected) {
                g2.setColor(Theme.TEXT);
                g2.setStroke(new BasicStroke(2f));
                g2.drawOval(x - 2, y - 2, SIZE + 3, SIZE + 3);
            }
            x += SIZE + GAP;
        }
        g2.dispose();
    }
}
