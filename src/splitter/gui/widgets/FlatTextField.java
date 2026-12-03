package splitter.gui.widgets;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

import javax.swing.BorderFactory;
import javax.swing.JTextField;

import splitter.gui.Theme;

public class FlatTextField extends JTextField {
    private static final long serialVersionUID = 1L;

    private String placeholder;
    private String prefix;

    public FlatTextField(String placeholder, int columns) {
        super(columns);
        this.placeholder = placeholder;
        this.prefix = null;
        setOpaque(false);
        setFont(Theme.regular(13.5f));
        setForeground(Theme.TEXT);
        setCaretColor(Theme.TEXT);
        setSelectionColor(Theme.ACCENT_SOFT);
        setSelectedTextColor(Theme.TEXT);
        setDisabledTextColor(Theme.MUTED);
        setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                repaint();
            }
        });
    }

    public FlatTextField withPrefix(String prefix) {
        this.prefix = prefix;
        int width = getFontMetrics(Theme.medium(13.5f)).stringWidth(prefix);
        setBorder(BorderFactory.createEmptyBorder(9, 14 + width + 8, 9, 14));
        return this;
    }

    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(d.width, 40);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        g2.setColor(isEnabled() ? Theme.INPUT : Theme.SURFACE_2);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        Color line = hasFocus() ? Theme.ACCENT : Theme.INPUT_BORDER;
        g2.setColor(line);
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);

        FontMetrics fm = g2.getFontMetrics(getFont());
        int baseline = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
        if (prefix != null) {
            g2.setFont(Theme.medium(13.5f));
            g2.setColor(Theme.MUTED);
            g2.drawString(prefix, 14, baseline);
        }
        if (getText().isEmpty() && placeholder != null && !placeholder.isEmpty()) {
            Insets in = getInsets();
            g2.setFont(getFont());
            g2.setColor(Theme.FAINT);
            g2.drawString(placeholder, in.left, baseline);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
