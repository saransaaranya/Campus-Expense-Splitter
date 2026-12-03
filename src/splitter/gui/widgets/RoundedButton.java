package splitter.gui.widgets;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.BorderFactory;
import javax.swing.JButton;

import splitter.gui.Theme;

public class RoundedButton extends JButton {
    private static final long serialVersionUID = 1L;

    public enum Kind {
        PRIMARY, SECONDARY, GHOST, DANGER, QUIET_DANGER
    }

    private Kind kind;
    private LineIcon icon;

    public RoundedButton(String text, Kind kind) {
        super(text);
        this.kind = kind;
        setFont(Theme.semibold(13));
        setForeground(normalColor());
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setIconTextGap(8);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        getModel().addChangeListener(e -> {
            Color c = getModel().isRollover() && kind == Kind.QUIET_DANGER ? Theme.RED : normalColor();
            if (!c.equals(getForeground())) {
                setForeground(c);
                if (icon != null) {
                    icon.setColor(c);
                }
            }
        });
    }

    public RoundedButton(String text, Kind kind, LineIcon.Shape shape) {
        this(text, kind);
        icon = new LineIcon(shape, 16, normalColor());
        setIcon(icon);
    }

    private Color normalColor() {
        if (kind == Kind.PRIMARY) {
            return Theme.INK_TEXT;
        }
        if (kind == Kind.DANGER) {
            return Theme.isDark() ? Theme.BG : Color.WHITE;
        }
        if (kind == Kind.QUIET_DANGER) {
            return Theme.MUTED;
        }
        return Theme.TEXT;
    }

    public RoundedButton iconOnly(String tooltip) {
        setText(null);
        setToolTipText(tooltip);
        setBorder(BorderFactory.createEmptyBorder(9, 9, 9, 9));
        return this;
    }

    public RoundedButton small() {
        setFont(Theme.semibold(12.5f));
        setBorder(BorderFactory.createEmptyBorder(7, 13, 7, 13));
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        boolean hover = getModel().isRollover();
        boolean pressed = getModel().isPressed();
        Color fill = null;
        Color line = null;

        if (kind == Kind.PRIMARY) {
            fill = pressed ? Theme.INK.darker() : (hover ? Theme.INK_HOVER : Theme.INK);
        } else if (kind == Kind.SECONDARY) {
            fill = hover ? Theme.SURFACE_2 : Theme.INPUT;
            line = Theme.INPUT_BORDER;
        } else if (kind == Kind.GHOST) {
            fill = hover ? Theme.SURFACE_3 : null;
        } else if (kind == Kind.DANGER) {
            fill = pressed ? Theme.RED.darker() : (hover ? Theme.mix(Theme.RED, Theme.SURFACE, 0.85) : Theme.RED);
        } else {
            fill = hover ? Theme.mix(Theme.RED, Theme.BG, 0.09) : null;
        }
        if (!isEnabled()) {
            g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.45f));
        }
        if (fill != null) {
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        }
        if (line != null) {
            g2.setColor(line);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
