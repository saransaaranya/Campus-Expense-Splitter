package splitter.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.time.YearMonth;

import javax.swing.JComponent;

import splitter.model.Budget;
import splitter.model.Summary;

public class BudgetRow extends JComponent {
    private static final long serialVersionUID = 1L;

    private Budget budget;
    private double spent;
    private double forecast;
    private boolean current;

    public BudgetRow(Budget budget, Summary summary, YearMonth month) {
        this.budget = budget;
        this.spent = summary.spentIn(budget.getCategory(), budget.getCurrency(), month);
        this.forecast = Summary.forecast(spent, month);
        this.current = month.equals(YearMonth.now());
    }

    public static Color colorFor(double used) {
        return used > 1.0001 ? Theme.RED : (used >= 0.8 ? Theme.AMBER : Theme.ACCENT);
    }

    public String status() {
        double used = spent / budget.getLimit();
        String cur = budget.getCurrency();
        if (used > 1.0001) {
            return "Over by " + Theme.money(cur, spent - budget.getLimit());
        }
        String text = Math.round(used * 100) + "% used";
        boolean forecastReady = java.time.LocalDate.now().getDayOfMonth() >= Summary.FORECAST_FROM_DAY;
        if (current && forecastReady && forecast > budget.getLimit() + 0.005) {
            text += "  \u00b7  on pace for " + Theme.money(cur, forecast);
        } else if (current) {
            text += "  \u00b7  " + Theme.money(cur, budget.getLimit() - spent) + " left";
        }
        return text;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(300, 58);
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, 58);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        int w = getWidth();
        double used = spent / budget.getLimit();
        Color c = colorFor(used);
        if (current && used <= 1.0001 && forecast > budget.getLimit() + 0.005
                && java.time.LocalDate.now().getDayOfMonth() >= Summary.FORECAST_FROM_DAY) {
            c = Theme.AMBER;
        }
        g2.setFont(Theme.semibold(13));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(Theme.TEXT);
        g2.drawString(budget.getCategory(), 0, 16);
        String right = Theme.money(budget.getCurrency(), spent) + " of " + Theme.money(budget.getCurrency(), budget.getLimit());
        g2.setFont(Theme.medium(12.5f));
        fm = g2.getFontMetrics();
        g2.setColor(Theme.MUTED);
        g2.drawString(right, w - fm.stringWidth(right), 16);
        g2.setColor(Theme.mix(c, Theme.SURFACE, Theme.isDark() ? 0.22 : 0.16));
        g2.fillRoundRect(0, 24, w, 8, 8, 8);
        int fill = (int) Math.round(w * Math.min(1, used));
        if (fill > 0) {
            g2.setColor(c);
            g2.fillRoundRect(0, 24, Math.max(fill, 8), 8, 8, 8);
        }
        g2.setFont(Theme.regular(12));
        g2.setColor(c.equals(Theme.ACCENT) ? Theme.MUTED : c);
        g2.drawString(status(), 0, 50);
        g2.dispose();
    }
}
