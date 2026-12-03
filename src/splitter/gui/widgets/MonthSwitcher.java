package splitter.gui.widgets;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

import splitter.gui.Theme;

public class MonthSwitcher extends RoundedPanel {
    private static final long serialVersionUID = 1L;

    private YearMonth month;
    private boolean allowAll;
    private JLabel label;
    private List<ActionListener> listeners = new ArrayList<ActionListener>();

    public MonthSwitcher(boolean allowAll) {
        super(new BorderLayout(), Theme.INPUT, Theme.INPUT_BORDER, 12);
        this.allowAll = allowAll;
        this.month = YearMonth.now();
        setBorder(BorderFactory.createEmptyBorder(1, 2, 1, 2));
        RoundedButton prev = new RoundedButton("", RoundedButton.Kind.GHOST, LineIcon.Shape.LEFT).iconOnly("Previous month");
        RoundedButton next = new RoundedButton("", RoundedButton.Kind.GHOST, LineIcon.Shape.RIGHT).iconOnly("Next month");
        prev.setBorder(BorderFactory.createEmptyBorder(7, 7, 7, 7));
        next.setBorder(BorderFactory.createEmptyBorder(7, 7, 7, 7));
        label = Theme.label("", Theme.semibold(13), Theme.TEXT);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        label.setPreferredSize(new Dimension(allowAll ? 124 : 116, 20));
        if (allowAll) {
            label.setToolTipText("Click to switch between this month and all time");
            label.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            label.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    month = month == null ? YearMonth.now() : null;
                    changed();
                }
            });
        }
        prev.addActionListener(e -> {
            month = (month == null ? YearMonth.now() : month).minusMonths(1);
            changed();
        });
        next.addActionListener(e -> {
            month = (month == null ? YearMonth.now() : month).plusMonths(1);
            changed();
        });
        add(prev, BorderLayout.WEST);
        add(label, BorderLayout.CENTER);
        add(next, BorderLayout.EAST);
        update();
    }

    private void changed() {
        update();
        for (ActionListener l : listeners) {
            l.actionPerformed(new ActionEvent(this, ActionEvent.ACTION_PERFORMED, "month"));
        }
    }

    private void update() {
        label.setText(month == null ? "All time"
                : month.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + month.getYear());
    }

    public void addActionListener(ActionListener l) {
        listeners.add(l);
    }

    public YearMonth getMonth() {
        return month;
    }

    public void setMonth(YearMonth m) {
        this.month = m;
        update();
    }

    public String describe() {
        if (month == null) {
            return "all time";
        }
        return month.equals(YearMonth.now()) ? "this month"
                : month.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + month.getYear();
    }
}
