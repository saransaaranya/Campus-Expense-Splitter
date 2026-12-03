package splitter.gui.widgets;

import java.awt.Component;
import java.awt.Dimension;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JScrollPane;

import splitter.gui.Theme;

public class Styles {

    public static JScrollPane scroll(Component view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUI(new ModernScrollBarUI());
        sp.getHorizontalScrollBar().setUI(new ModernScrollBarUI());
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(12, 0));
        sp.getVerticalScrollBar().setUnitIncrement(16);
        sp.setCorner(JScrollPane.UPPER_RIGHT_CORNER, null);
        return sp;
    }

    public static void styleCombo(JComboBox<?> combo) {
        combo.setUI(new ModernComboBoxUI());
        combo.setOpaque(false);
        combo.setFont(Theme.regular(13.5f));
        combo.setForeground(Theme.TEXT);
        combo.setBackground(Theme.INPUT);
        combo.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));
        combo.setPreferredSize(new Dimension(Math.max(combo.getPreferredSize().width + 24, 150), 40));
        combo.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean sel,
                    boolean focus) {
                JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, sel, false);
                l.setFont(Theme.regular(13.5f));
                l.setForeground(Theme.TEXT);
                l.setBackground(sel && index >= 0 ? Theme.ACCENT_SOFT : Theme.INPUT);
                l.setOpaque(index >= 0);
                l.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
                return l;
            }
        });
    }
}
