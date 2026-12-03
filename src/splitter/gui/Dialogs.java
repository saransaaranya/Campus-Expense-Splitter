package splitter.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Dimension;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.Point;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.RootPaneContainer;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import splitter.gui.widgets.RoundedButton;
import splitter.gui.widgets.RoundedPanel;

public class Dialogs {

    public static void info(Component parent, String title, String message) {
        show(parent, title, null, messageBody(message, new BadgeIcon(Theme.ACCENT, "i")), "OK", null, false);
    }

    public static void error(Component parent, String message) {
        if (message == null || message.trim().isEmpty()) {
            message = "Something went wrong. Please check the values and try again.";
        }
        show(parent, "That didn't work", null, messageBody(message, new BadgeIcon(Theme.RED, "!")), "OK", null, false);
    }

    public static boolean confirm(Component parent, String title, String message, String okText, boolean danger) {
        Color c = danger ? Theme.RED : Theme.ACCENT;
        return show(parent, title, null, messageBody(message, new BadgeIcon(c, danger ? "!" : "?")), okText, "Cancel", danger);
    }

    public static boolean form(Component parent, String title, String subtitle, JComponent body, String okText) {
        return show(parent, title, subtitle, body, okText, "Cancel", false);
    }

    public static class Cancelled extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    public interface Check {
        void run() throws Exception;
    }

    public static boolean edit(Component parent, String title, String subtitle, JComponent body, String okText,
            JComponent leftFooter, final Check onOk) {
        final boolean[] result = { false };
        final JDialog d = new JDialog(windowOf(parent), title, JDialog.DEFAULT_MODALITY_TYPE);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        RoundedButton cancel = new RoundedButton("Cancel", RoundedButton.Kind.GHOST);
        cancel.addActionListener(e -> d.dispose());
        RoundedButton ok = new RoundedButton(okText, RoundedButton.Kind.PRIMARY);
        ok.addActionListener(e -> {
            try {
                onOk.run();
                result[0] = true;
                d.dispose();
            } catch (Cancelled ex) {
                return;
            } catch (Exception ex) {
                error(d, ex.getMessage());
            }
        });
        buttons.add(cancel);
        buttons.add(ok);
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        if (leftFooter != null) {
            footer.add(leftFooter, BorderLayout.WEST);
        }
        footer.add(buttons, BorderLayout.EAST);
        decorate(d, title, subtitle, body, footer);
        d.getRootPane().setDefaultButton(ok);
        present(d);
        return result[0];
    }

    public static void closeWindowOf(Component c) {
        Window w = windowOf(c);
        if (w != null) {
            w.dispose();
        }
    }

    public static boolean show(Component parent, String title, String subtitle, JComponent body, String okText,
            String cancelText, boolean danger) {
        final boolean[] result = { false };
        final JDialog d = new JDialog(windowOf(parent), title, JDialog.DEFAULT_MODALITY_TYPE);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        if (cancelText != null) {
            RoundedButton cancel = new RoundedButton(cancelText, RoundedButton.Kind.GHOST);
            cancel.addActionListener(e -> d.dispose());
            buttons.add(cancel);
        }
        RoundedButton ok = new RoundedButton(okText, danger ? RoundedButton.Kind.DANGER : RoundedButton.Kind.PRIMARY);
        ok.addActionListener(e -> {
            result[0] = true;
            d.dispose();
        });
        buttons.add(ok);

        decorate(d, title, subtitle, body, buttons);
        d.getRootPane().setDefaultButton(ok);
        present(d);
        return result[0];
    }

    public static void decorate(final JDialog d, String title, String subtitle, JComponent body, JComponent footer) {
        d.setUndecorated(true);
        DialogRoot root = new DialogRoot();
        root.setBorder(BorderFactory.createEmptyBorder(30, 30, 24, 30));

        JPanel head = new JPanel(new BorderLayout(0, 6));
        head.setOpaque(false);
        head.add(Theme.label(title, Theme.semibold(18), Theme.TEXT), BorderLayout.NORTH);
        if (subtitle != null) {
            head.add(Theme.label(subtitle, Theme.regular(13), Theme.MUTED), BorderLayout.CENTER);
        }
        root.add(head, BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);
        JPanel foot = new JPanel(new BorderLayout());
        foot.setOpaque(false);
        foot.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        foot.add(footer, BorderLayout.CENTER);
        root.add(foot, BorderLayout.SOUTH);
        d.setContentPane(new Scrim(d, root));
        d.getRootPane().registerKeyboardAction(e -> d.dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    public static void present(JDialog d) {
        Window owner = d.getOwner();
        Scrim scrim = d.getContentPane() instanceof Scrim ? (Scrim) d.getContentPane() : null;
        if (scrim != null && owner != null && owner.isShowing() && owner instanceof RootPaneContainer) {
            JRootPane rp = ((RootPaneContainer) owner).getRootPane();
            scrim.backdrop = snapshot(rp);
            Point at = rp.getLocationOnScreen();
            d.setBounds(at.x, at.y, rp.getWidth(), rp.getHeight());
        } else {
            if (scrim != null) {
                scrim.setBorder(BorderFactory.createEmptyBorder(40, 40, 40, 40));
            }
            d.pack();
            d.setLocationRelativeTo(owner);
        }
        d.setVisible(true);
    }

    public static void relayout(Window w) {
        if (w == null) {
            return;
        }
        if (w instanceof RootPaneContainer && ((RootPaneContainer) w).getContentPane() instanceof Scrim
                && ((Scrim) ((RootPaneContainer) w).getContentPane()).backdrop != null) {
            ((RootPaneContainer) w).getContentPane().revalidate();
            ((RootPaneContainer) w).getContentPane().repaint();
        } else if (w.isShowing()) {
            w.pack();
        }
    }

    public static void minWidth(JDialog d, int width) {
        if (d.getContentPane() instanceof Scrim) {
            ((Scrim) d.getContentPane()).card.minWidth = width;
        }
    }

    private static BufferedImage snapshot(JComponent c) {
        int w = Math.max(1, c.getWidth());
        int h = Math.max(1, c.getHeight());
        BufferedImage full = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = full.createGraphics();
        c.paint(g);
        g.dispose();
        BufferedImage small = full;
        for (int i = 0; i < 4; i++) {
            int nw = Math.max(1, small.getWidth() / 2);
            int nh = Math.max(1, small.getHeight() / 2);
            BufferedImage next = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = next.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(small, 0, 0, nw, nh, null);
            g2.dispose();
            small = next;
        }
        return small;
    }

    static class Scrim extends JPanel {
        private static final long serialVersionUID = 1L;

        BufferedImage backdrop;
        DialogRoot card;

        Scrim(final JDialog d, DialogRoot card) {
            super(null);
            this.card = card;
            setOpaque(true);
            add(card);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (!Scrim.this.card.getBounds().contains(e.getPoint())) {
                        d.dispose();
                    }
                }
            });
            card.addMouseListener(new MouseAdapter() {
            });
        }

        @Override
        public void doLayout() {
            Dimension p = card.getPreferredSize();
            java.awt.Insets in = getInsets();
            int availW = getWidth() - in.left - in.right;
            int availH = getHeight() - in.top - in.bottom;
            int margin = backdrop == null ? 0 : 24;
            int w = Math.min(p.width, availW - margin * 2);
            int h = Math.min(p.height, availH - margin * 2);
            card.setBounds(in.left + (availW - w) / 2, in.top + (availH - h) / 2, w, h);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension p = card.getPreferredSize();
            java.awt.Insets in = getInsets();
            return new Dimension(p.width + in.left + in.right, p.height + in.top + in.bottom);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            int w = getWidth();
            int h = getHeight();
            if (backdrop != null) {
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.drawImage(backdrop, 0, 0, w, h, null);
                g2.setColor(Theme.isDark() ? new Color(10, 8, 6, 120) : new Color(46, 40, 32, 92));
                g2.fillRect(0, 0, w, h);
            } else {
                g2.setColor(Theme.BG);
                g2.fillRect(0, 0, w, h);
            }
            Theme.smooth(g2);
            java.awt.Rectangle r = card.getBounds();
            for (int i = 0; i < 16; i++) {
                int alpha = (int) (3 + 10 * Math.pow((16 - i) / 16.0, 2));
                g2.setColor(new Color(15, 12, 8, Theme.isDark() ? alpha + 6 : alpha));
                int grow = i + 1;
                g2.fillRoundRect(r.x - grow, r.y - grow + 6, r.width + grow * 2, r.height + grow * 2, 22 + grow * 2,
                        22 + grow * 2);
            }
            g2.dispose();
        }
    }

    public static JComponent messageBody(String message, Icon icon) {
        String html = message.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
        JLabel l = new JLabel("<html><div style='width:320px'>" + html + "</div></html>");
        l.setFont(Theme.regular(14));
        l.setForeground(Theme.TEXT);
        l.setIcon(icon);
        l.setIconTextGap(14);
        l.setVerticalTextPosition(JLabel.TOP);
        return l;
    }

    public static Window windowOf(Component c) {
        if (c instanceof Window) {
            return (Window) c;
        }
        return c == null ? null : SwingUtilities.getWindowAncestor(c);
    }

    static class DialogRoot extends JPanel {
        private static final long serialVersionUID = 1L;
        int minWidth;

        DialogRoot() {
            super(new BorderLayout(0, 22));
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(Math.max(d.width, minWidth), d.height);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            int w = getWidth();
            int h = getHeight();
            java.awt.Shape shape = new java.awt.geom.RoundRectangle2D.Double(0, 0, w - 1, h - 1, 22, 22);
            g2.setColor(Theme.SURFACE);
            g2.fill(shape);
            g2.clip(shape);
            Color a = Theme.ACCENT;
            g2.setPaint(new java.awt.GradientPaint(0, 0, new Color(a.getRed(), a.getGreen(), a.getBlue(),
                    Theme.isDark() ? 46 : 34), 0, 120, new Color(a.getRed(), a.getGreen(), a.getBlue(), 0)));
            g2.fillRect(0, 0, w, 120);
            g2.setStroke(new java.awt.BasicStroke(1.1f));
            for (int i = 0; i < 4; i++) {
                int r = 40 + i * 26;
                g2.setColor(new Color(a.getRed(), a.getGreen(), a.getBlue(), Math.max(8, (Theme.isDark() ? 44 : 40) - i * 7)));
                g2.drawOval(w + 10 - r, -20 - r, r * 2, r * 2);
            }
            g2.setColor(a);
            g2.fillRect(0, 0, w, 3);
            g2.setClip(null);
            g2.setColor(Theme.mix(Theme.TEXT, Theme.SURFACE, 0.22));
            g2.draw(shape);
            g2.dispose();
        }
    }

    public static class BadgeIcon implements Icon {
        private Color color;
        private String symbol;

        public BadgeIcon(Color color, String symbol) {
            this.color = color;
            this.symbol = symbol;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setColor(Theme.mix(color, Theme.SURFACE, Theme.isDark() ? 0.22 : 0.12));
            g2.fillOval(x, y, 34, 34);
            g2.setColor(color);
            g2.setFont(Theme.bold(16));
            int w = g2.getFontMetrics().stringWidth(symbol);
            g2.drawString(symbol, x + (34 - w) / 2, y + 23);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 34;
        }

        @Override
        public int getIconHeight() {
            return 34;
        }
    }
}
