package splitter.gui.widgets;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComponent;

import splitter.gui.Theme;

public class SegmentedControl extends JComponent {
    private static final long serialVersionUID = 1L;

    private String[] options;
    private int selected;
    private int hover;
    private List<ActionListener> listeners;

    public SegmentedControl(String... options) {
        this.options = options;
        this.selected = 0;
        this.hover = -1;
        this.listeners = new ArrayList<ActionListener>();
        setFont(Theme.medium(13));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int i = indexAt(e.getX());
                if (i >= 0 && i != selected) {
                    setSelectedIndex(i);
                    for (ActionListener l : listeners) {
                        l.actionPerformed(new ActionEvent(SegmentedControl.this, ActionEvent.ACTION_PERFORMED, getSelected()));
                    }
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                hover = indexAt(e.getX());
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = -1;
                repaint();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    public void addActionListener(ActionListener l) {
        listeners.add(l);
    }

    public String getSelected() {
        return options[selected];
    }

    public void setSelectedIndex(int i) {
        selected = i;
        repaint();
    }

    public void setSelected(String option) {
        for (int i = 0; i < options.length; i++) {
            if (options[i].equals(option)) {
                setSelectedIndex(i);
            }
        }
    }

    private int segmentWidth(FontMetrics fm, int i) {
        return fm.stringWidth(options[i]) + 28;
    }

    private int indexAt(int x) {
        FontMetrics fm = getFontMetrics(getFont());
        int pos = 4;
        for (int i = 0; i < options.length; i++) {
            int w = segmentWidth(fm, i);
            if (x >= pos && x < pos + w) {
                return i;
            }
            pos += w;
        }
        return -1;
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        int width = 8;
        for (int i = 0; i < options.length; i++) {
            width += segmentWidth(fm, i);
        }
        return new Dimension(width, 38);
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        int h = getPreferredSize().height;
        g2.setColor(Theme.SURFACE_2);
        g2.fillRoundRect(0, 0, getPreferredSize().width - 1, h - 1, 12, 12);
        g2.setColor(Theme.BORDER);
        g2.drawRoundRect(0, 0, getPreferredSize().width - 1, h - 1, 12, 12);

        FontMetrics fm = g2.getFontMetrics(getFont());
        int pos = 4;
        for (int i = 0; i < options.length; i++) {
            int w = segmentWidth(fm, i);
            if (i == selected) {
                g2.setColor(Theme.INPUT);
                g2.fillRoundRect(pos, 4, w, h - 9, 9, 9);
                g2.setColor(Theme.INPUT_BORDER);
                g2.drawRoundRect(pos, 4, w, h - 9, 9, 9);
            } else if (i == hover) {
                g2.setColor(Theme.SURFACE_3);
                g2.fillRoundRect(pos, 4, w, h - 9, 9, 9);
            }
            g2.setFont(i == selected ? Theme.semibold(13) : getFont());
            g2.setColor(i == selected ? Theme.TEXT : Theme.MUTED);
            FontMetrics f2 = g2.getFontMetrics();
            int tx = pos + (w - f2.stringWidth(options[i])) / 2;
            int ty = (h - f2.getHeight()) / 2 + f2.getAscent();
            g2.drawString(options[i], tx, ty);
            pos += w;
        }
        g2.dispose();
    }

    @Override
    public java.awt.Dimension getMinimumSize() {
        return getPreferredSize();
    }
}
