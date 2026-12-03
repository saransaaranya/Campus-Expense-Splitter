package splitter.gui.widgets;

import java.awt.BorderLayout;
import java.awt.Color;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JLabel;

import splitter.gui.Theme;

public class StatCard extends RoundedPanel {
    private static final long serialVersionUID = 1L;

    private JLabel valueLabel;
    private JLabel hintLabel;
    private Color accent;

    public StatCard(String title) {
        super(new BorderLayout(0, 6));
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        add(Theme.label(title, Theme.medium(12.5f), Theme.MUTED), BorderLayout.NORTH);
        valueLabel = Theme.label("-", Theme.semibold(21), Theme.TEXT);
        add(valueLabel, BorderLayout.CENTER);
        hintLabel = Theme.label(" ", Theme.regular(12), Theme.FAINT);
        hintLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        add(hintLabel, BorderLayout.SOUTH);
    }

    @Override
    protected void paintComponent(java.awt.Graphics g) {
        super.paintComponent(g);
        java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
        Theme.smooth(g2);
        int w = getWidth();
        int h = getHeight();
        g2.setClip(new java.awt.geom.RoundRectangle2D.Double(1, 1, w - 2, h - 2, 16, 16));
        Color c = accent == null || accent.equals(Theme.TEXT) || accent.equals(Theme.MUTED) ? Theme.ACCENT : accent;
        BackdropPanel.glow(g2, w - 6, 4, 92, c, Theme.isDark() ? 0.22f : 0.18f);
        BackdropPanel.rings(g2, w + 4, -6, 3, 34, 18, c, Theme.isDark() ? 60 : 52);
        g2.setColor(c);
        g2.fillRoundRect(20, h - 5, 26, 3, 3, 3);
        g2.dispose();
    }

    public void setValue(String value, Color color) {
        accent = color;
        valueLabel.setFont(Theme.semibold(21));
        valueLabel.setText(value);
        valueLabel.setForeground(color);
    }

    public void setMoney(Map<String, Double> values, Color color, String empty) {
        accent = color;
        if (values.isEmpty()) {
            setValue(empty, Theme.MUTED);
            return;
        }
        StringBuilder sb = new StringBuilder("<html>");
        boolean first = true;
        for (Map.Entry<String, Double> e : values.entrySet()) {
            sb.append(first ? "" : "<br>").append(Theme.money(e.getKey(), Math.abs(e.getValue())));
            first = false;
        }
        valueLabel.setFont(Theme.semibold(values.size() > 1 ? 16.5f : 21));
        valueLabel.setText(sb.append("</html>").toString());
        valueLabel.setForeground(color);
    }

    public void setHint(String hint) {
        hintLabel.setText(hint == null || hint.isEmpty() ? " " : hint);
    }
}
