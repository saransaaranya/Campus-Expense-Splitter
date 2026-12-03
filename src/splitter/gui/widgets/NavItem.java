package splitter.gui.widgets;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.JComponent;

import splitter.gui.Theme;

public class NavItem extends JComponent {
    private static final long serialVersionUID = 1L;

    private String text;
    private String badge;
    private Color dot;
    private LineIcon icon;
    private boolean selected;
    private boolean hover;

    public NavItem(String text, Color dot, LineIcon.Shape shape, final Runnable onClick) {
        this.text = text;
        this.dot = dot;
        this.badge = "";
        if (shape != null) {
            this.icon = new LineIcon(shape, 18, Theme.MUTED);
        }
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                onClick.run();
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                repaint();
            }
        });
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        repaint();
    }

    public void setText(String text) {
        this.text = text;
        repaint();
    }

    public void setBadge(String badge) {
        this.badge = badge;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(200, 40);
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, 40);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        if (selected) {
            g2.setColor(Theme.INPUT);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g2.setColor(Theme.BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        } else if (hover) {
            g2.setColor(Theme.SURFACE_3);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        }
        int x = 14;
        Color textColor = selected ? Theme.TEXT : (hover ? Theme.TEXT : Theme.MUTED);
        if (icon != null) {
            icon.setColor(selected ? Theme.ACCENT : textColor);
            icon.paintIcon(this, g2, x, (getHeight() - 18) / 2);
            x += 30;
        } else if (dot != null) {
            g2.setColor(dot);
            g2.fillOval(x + 5, getHeight() / 2 - 4, 8, 8);
            x += 30;
        }
        g2.setFont(selected ? Theme.semibold(13.5f) : Theme.medium(13.5f));
        g2.setColor(textColor);
        FontMetrics fm = g2.getFontMetrics();
        int ty = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
        int maxWidth = getWidth() - x - (badge.isEmpty() ? 12 : 50);
        String shown = text;
        if (fm.stringWidth(shown) > maxWidth) {
            while (shown.length() > 1 && fm.stringWidth(shown + "...") > maxWidth) {
                shown = shown.substring(0, shown.length() - 1);
            }
            shown = shown + "...";
        }
        g2.drawString(shown, x, ty);

        if (!badge.isEmpty()) {
            g2.setFont(Theme.medium(12));
            FontMetrics bf = g2.getFontMetrics();
            int bx = getWidth() - bf.stringWidth(badge) - 14;
            g2.setColor(selected ? Theme.MUTED : Theme.FAINT);
            g2.drawString(badge, bx, (getHeight() - bf.getHeight()) / 2 + bf.getAscent());
        }
        g2.dispose();
    }
}
