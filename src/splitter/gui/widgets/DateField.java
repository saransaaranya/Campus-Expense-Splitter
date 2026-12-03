package splitter.gui.widgets;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;

import splitter.gui.Theme;

public class DateField extends JPanel {
    private static final long serialVersionUID = 1L;

    public static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter[] INPUTS = { FORMAT, DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("d-M-yyyy"), DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ISO_LOCAL_DATE };

    private FlatTextField field;
    private YearMonth showing;
    private JPopupMenu popup;
    private JPanel grid;
    private JLabel monthLabel;

    public DateField(LocalDate initial) {
        super(new BorderLayout(8, 0));
        setOpaque(false);
        field = new FlatTextField("dd MMM yyyy", 10);
        field.setText((initial == null ? LocalDate.now() : initial).format(FORMAT));
        RoundedButton pick = new RoundedButton("", RoundedButton.Kind.SECONDARY, LineIcon.Shape.CALENDAR)
                .iconOnly("Pick a date");
        pick.setFocusable(false);
        pick.addActionListener(e -> openCalendar());
        add(field, BorderLayout.CENTER);
        add(pick, BorderLayout.EAST);
    }

    public LocalDate getDate() {
        String text = field.getText().trim();
        for (DateTimeFormatter f : INPUTS) {
            try {
                return LocalDate.parse(text, f);
            } catch (DateTimeParseException e) {
                continue;
            }
        }
        throw new IllegalArgumentException("The date must look like " + LocalDate.now().format(FORMAT)
                + " (or use the calendar button).");
    }

    public void setDate(LocalDate date) {
        field.setText(date.format(FORMAT));
    }

    private void openCalendar() {
        LocalDate current;
        try {
            current = getDate();
        } catch (IllegalArgumentException e) {
            current = LocalDate.now();
        }
        showing = YearMonth.from(current);
        popup = new JPopupMenu();
        popup.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        RoundedPanel body = new RoundedPanel(new BorderLayout(0, 10), Theme.SURFACE, null, 0);
        body.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        monthLabel = Theme.label("", Theme.semibold(13.5f), Theme.TEXT);
        monthLabel.setHorizontalAlignment(SwingConstants.CENTER);
        RoundedButton prev = new RoundedButton("", RoundedButton.Kind.GHOST, LineIcon.Shape.LEFT).iconOnly("Previous month");
        RoundedButton next = new RoundedButton("", RoundedButton.Kind.GHOST, LineIcon.Shape.RIGHT).iconOnly("Next month");
        prev.setFocusable(false);
        next.setFocusable(false);
        prev.addActionListener(e -> {
            showing = showing.minusMonths(1);
            fill();
        });
        next.addActionListener(e -> {
            showing = showing.plusMonths(1);
            fill();
        });
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(prev, BorderLayout.WEST);
        head.add(monthLabel, BorderLayout.CENTER);
        head.add(next, BorderLayout.EAST);
        grid = new JPanel(new GridLayout(7, 7, 2, 2));
        grid.setOpaque(false);
        RoundedButton today = new RoundedButton("Today", RoundedButton.Kind.GHOST).small();
        today.setFocusable(false);
        today.addActionListener(e -> choose(LocalDate.now()));
        body.add(head, BorderLayout.NORTH);
        body.add(grid, BorderLayout.CENTER);
        body.add(today, BorderLayout.SOUTH);
        popup.add(body);
        fill();
        popup.show(this, getWidth() - 290, getHeight() + 4);
    }

    private void fill() {
        grid.removeAll();
        monthLabel.setText(showing.getMonth().getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH) + " "
                + showing.getYear());
        String[] days = { "Mo", "Tu", "We", "Th", "Fr", "Sa", "Su" };
        for (String d : days) {
            JLabel l = Theme.label(d, Theme.medium(11.5f), Theme.FAINT);
            l.setHorizontalAlignment(SwingConstants.CENTER);
            grid.add(l);
        }
        LocalDate first = showing.atDay(1);
        int offset = first.getDayOfWeek().getValue() - DayOfWeek.MONDAY.getValue();
        LocalDate selected;
        try {
            selected = getDate();
        } catch (IllegalArgumentException e) {
            selected = null;
        }
        for (int i = 0; i < 42; i++) {
            LocalDate day = first.plusDays(i - offset);
            grid.add(new Day(day, day.getMonthValue() == showing.getMonthValue(), day.equals(selected)));
        }
        grid.revalidate();
        grid.repaint();
        popup.pack();
    }

    private void choose(LocalDate d) {
        setDate(d);
        popup.setVisible(false);
    }

    private class Day extends JComponent {
        private static final long serialVersionUID = 1L;
        private LocalDate date;
        private boolean inMonth;
        private boolean selected;
        private boolean hover;

        Day(LocalDate date, boolean inMonth, boolean selected) {
            this.date = date;
            this.inMonth = inMonth;
            this.selected = selected;
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    choose(Day.this.date);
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

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(36, 32);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            boolean today = date.equals(LocalDate.now());
            if (selected) {
                g2.setColor(Theme.INK);
                g2.fillRoundRect(2, 1, getWidth() - 4, getHeight() - 2, 10, 10);
            } else if (hover) {
                g2.setColor(Theme.SURFACE_3);
                g2.fillRoundRect(2, 1, getWidth() - 4, getHeight() - 2, 10, 10);
            }
            if (today && !selected) {
                g2.setColor(Theme.ACCENT);
                g2.drawRoundRect(2, 1, getWidth() - 5, getHeight() - 3, 10, 10);
            }
            String text = String.valueOf(date.getDayOfMonth());
            g2.setFont(selected || today ? Theme.semibold(12.5f) : Theme.regular(12.5f));
            Color c = selected ? Theme.INK_TEXT : (inMonth ? Theme.TEXT : Theme.FAINT);
            g2.setColor(c);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(text, (getWidth() - fm.stringWidth(text)) / 2, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }
}
