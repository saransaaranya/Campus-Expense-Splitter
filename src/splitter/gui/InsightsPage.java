package splitter.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import splitter.gui.widgets.BarChart;
import splitter.gui.widgets.ColorMenu;
import splitter.gui.widgets.DonutChart;
import splitter.gui.widgets.LineIcon;
import splitter.gui.widgets.MonthSwitcher;
import splitter.gui.widgets.RoundedButton;
import splitter.gui.widgets.RoundedPanel;
import splitter.gui.widgets.StatCard;
import splitter.gui.widgets.Styles;
import splitter.model.AppData;
import splitter.model.Budget;
import splitter.model.LedgerEntry;
import splitter.model.Summary;

public class InsightsPage extends Page {
    private static final long serialVersionUID = 1L;

    private MonthSwitcher month;
    private JComboBox<String> currency;
    private boolean filling;
    private StatCard spentCard;
    private StatCard dailyCard;
    private StatCard forecastCard;
    private StatCard topCard;
    private DonutChart donut;
    private JPanel legend;
    private JPanel budgets;
    private BarChart bars;
    private JLabel donutTitle;

    public InsightsPage(final MainGUI gui) {
        super(gui);
        month = new MonthSwitcher(false);
        month.addActionListener(e -> refresh());
        currency = new JComboBox<String>();
        Styles.styleCombo(currency);
        currency.setPreferredSize(new Dimension(112, 40));
        currency.addActionListener(e -> {
            if (!filling) {
                refresh();
            }
        });
        RoundedButton edit = new RoundedButton("Budgets", RoundedButton.Kind.SECONDARY, LineIcon.Shape.TARGET);
        edit.addActionListener(e -> BudgetsDialog.open(gui));
        actions.add(month);
        actions.add(currency);
        actions.add(edit);

        spentCard = new StatCard("Spent");
        dailyCard = new StatCard("Daily average");
        forecastCard = new StatCard("Month-end forecast");
        topCard = new StatCard("Biggest category");

        donut = new DonutChart();
        donut.setPreferredSize(new Dimension(190, 190));
        legend = PersonDialog.column();
        donutTitle = Theme.label("Where it went", Theme.semibold(15), Theme.TEXT);
        RoundedPanel donutCard = card(donutTitle);
        JPanel donutBody = new JPanel(new BorderLayout(22, 0));
        donutBody.setOpaque(false);
        donutBody.add(donut, BorderLayout.WEST);
        donutBody.add(legend, BorderLayout.CENTER);
        donutCard.add(donutBody, BorderLayout.CENTER);

        budgets = PersonDialog.column();
        RoundedPanel budgetCard = card(Theme.label("Budgets", Theme.semibold(15), Theme.TEXT));
        budgetCard.add(budgets, BorderLayout.CENTER);

        JPanel middle = new JPanel(new GridLayout(1, 2, 16, 0));
        middle.setOpaque(false);
        middle.add(donutCard);
        middle.add(budgetCard);
        middle.setPreferredSize(new Dimension(800, 300));

        bars = new BarChart();
        bars.setPreferredSize(new Dimension(800, 210));
        RoundedPanel barCard = card(Theme.label("Last 6 months", Theme.semibold(15), Theme.TEXT));
        barCard.add(bars, BorderLayout.CENTER);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        for (java.awt.Component c : new java.awt.Component[] { statRow(spentCard, dailyCard, forecastCard, topCard),
                Box.createVerticalStrut(16), middle, Box.createVerticalStrut(16), barCard }) {
            ((javax.swing.JComponent) c).setAlignmentX(0f);
            content.add(c);
        }
        JScrollPane scroll = Styles.scroll(content);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        add(scroll, BorderLayout.CENTER);
    }

    private RoundedPanel card(JLabel title) {
        RoundedPanel p = new RoundedPanel(new BorderLayout(0, 16));
        p.setBorder(BorderFactory.createEmptyBorder(18, 22, 20, 22));
        p.add(title, BorderLayout.NORTH);
        return p;
    }

    private String cur() {
        Object c = currency.getSelectedItem();
        return c == null ? "AED" : c.toString();
    }

    private void fillCurrencies(Summary s) {
        Map<String, Integer> counts = new HashMap<String, Integer>();
        for (LedgerEntry e : s.personal()) {
            Integer n = counts.get(e.getCurrency());
            counts.put(e.getCurrency(), n == null ? 1 : n + 1);
        }
        for (Budget b : gui.getData().getBudgets()) {
            if (!counts.containsKey(b.getCurrency())) {
                counts.put(b.getCurrency(), 0);
            }
        }
        String best = "AED";
        int most = -1;
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            if (e.getValue() > most) {
                most = e.getValue();
                best = e.getKey();
            }
        }
        Object selected = currency.getSelectedItem();
        filling = true;
        currency.removeAllItems();
        for (String c : AppData.CURRENCIES) {
            if (counts.containsKey(c) || c.equals(best)) {
                currency.addItem(c);
            }
        }
        currency.setSelectedItem(selected != null && counts.containsKey(selected.toString()) ? selected : best);
        filling = false;
    }

    @Override
    public String title() {
        return "Insights";
    }

    @Override
    public String subtitle() {
        return "Where your money goes, from personal entries" + (gui.getData().isIncludeGroupShares()
                ? " and your share of group expenses." : ".");
    }

    @Override
    public void refresh() {
        Summary s = gui.summary();
        fillCurrencies(s);
        YearMonth m = month.getMonth();
        String c = cur();
        boolean current = m.equals(YearMonth.now());
        boolean future = m.isAfter(YearMonth.now());

        double spent = s.total(LedgerEntry.Type.EXPENSE, m, c);
        double received = s.total(LedgerEntry.Type.INCOME, m, c);
        spentCard.setValue(Theme.money(c, spent), Theme.TEXT);
        spentCard.setHint("Received " + Theme.money(c, received));
        int days = current ? LocalDate.now().getDayOfMonth() : m.lengthOfMonth();
        dailyCard.setValue(future ? "-" : Theme.money(c, spent / days), Theme.TEXT);
        dailyCard.setHint(future ? "Month hasn't started" : "Over " + days + (days == 1 ? " day" : " days"));
        if (current && LocalDate.now().getDayOfMonth() < Summary.FORECAST_FROM_DAY) {
            forecastCard.setValue("Too early", Theme.MUTED);
            forecastCard.setHint("Shows from day " + Summary.FORECAST_FROM_DAY + " of the month");
        } else if (current) {
            forecastCard.setValue(Theme.money(c, Summary.forecast(spent, m)), Theme.AMBER);
            forecastCard.setHint("If you keep spending at this pace");
        } else {
            forecastCard.setValue(future ? "-" : Theme.money(c, spent), Theme.TEXT);
            forecastCard.setHint(future ? "Month hasn't started" : "Final total for the month");
        }
        Map<String, Double> byCat = s.spentByCategory(m, c);
        if (byCat.isEmpty()) {
            topCard.setValue("None yet", Theme.MUTED);
            topCard.setHint("No spending this month");
        } else {
            Map.Entry<String, Double> top = byCat.entrySet().iterator().next();
            topCard.setValue(top.getKey(), Theme.categoryColor(top.getKey()).equals(Theme.MUTED) ? Theme.TEXT
                    : Theme.categoryColor(top.getKey()));
            topCard.setHint(Theme.money(c, top.getValue()) + "  \u00b7  " + Math.round(top.getValue() / spent * 100) + "%");
        }

        List<String> cats = gui.getData().getCategories();
        List<DonutChart.Slice> slices = new ArrayList<DonutChart.Slice>();
        legend.removeAll();
        int shown = 0;
        double rest = 0;
        for (Map.Entry<String, Double> e : byCat.entrySet()) {
            if (shown < 6) {
                int idx = cats.indexOf(e.getKey());
                Color col = Theme.series(idx < 0 ? shown + 3 : idx);
                slices.add(new DonutChart.Slice(e.getKey(), e.getValue(), col));
                legend.add(legendRow(col, e.getKey(), Theme.money(c, e.getValue()), Math.round(e.getValue() / spent * 100)));
                shown++;
            } else {
                rest += e.getValue();
            }
        }
        if (rest > 0) {
            slices.add(new DonutChart.Slice("More", rest, Theme.FAINT));
            legend.add(legendRow(Theme.FAINT, "Everything else", Theme.money(c, rest), Math.round(rest / spent * 100)));
        }
        if (byCat.isEmpty()) {
            legend.add(PersonDialog.left(Theme.label("<html><div style='width:220px'>Nothing spent in " + c + " "
                    + month.describe() + ".</div></html>", Theme.regular(13), Theme.MUTED)));
        }
        legend.revalidate();
        legend.repaint();
        donut.setData(slices, Theme.money(c, spent), Format.month(m));

        budgets.removeAll();
        boolean any = false;
        int count = 0;
        for (Budget b : gui.getData().getBudgets()) {
            if (!b.getCurrency().equals(c)) {
                continue;
            }
            any = true;
            if (count < 3) {
                BudgetRow row = new BudgetRow(b, s, m);
                row.setAlignmentX(0f);
                budgets.add(row);
                budgets.add(Box.createVerticalStrut(6));
            }
            count++;
        }
        if (count > 3) {
            budgets.add(PersonDialog.left(Theme.label("+ " + (count - 3) + " more. Open Budgets to see them all.",
                    Theme.regular(12.5f), Theme.FAINT)));
        }
        if (!any) {
            JLabel none = Theme.label("<html><div style='width:280px'>No budgets in " + c + " yet. A monthly limit per "
                    + "category shows how close you are, and warns you when you're on pace to go over.</div></html>",
                    Theme.regular(13), Theme.MUTED);
            budgets.add(PersonDialog.left(none));
            budgets.add(Box.createVerticalStrut(12));
            RoundedButton set = new RoundedButton("Set budgets", RoundedButton.Kind.SECONDARY, LineIcon.Shape.PLUS).small();
            set.addActionListener(e -> BudgetsDialog.open(gui));
            budgets.add(PersonDialog.left(set));
        }
        budgets.revalidate();
        budgets.repaint();

        List<String> labels = new ArrayList<String>();
        List<double[]> values = new ArrayList<double[]>();
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = m.minusMonths(i);
            labels.add(ym.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
            values.add(new double[] { s.total(LedgerEntry.Type.EXPENSE, ym, c), s.total(LedgerEntry.Type.INCOME, ym, c) });
        }
        bars.setData(labels, values, new String[] { "Spent", "Received" }, new Color[] { Theme.ACCENT, Theme.AMBER }, 5);
    }

    private JPanel legendRow(Color color, String label, String amount, long pct) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
        JLabel name = Theme.label(label, Theme.medium(13), Theme.TEXT);
        name.setIcon(new ColorMenu.Dot(color));
        name.setIconTextGap(9);
        JLabel right = Theme.label(amount + "   " + pct + "%", Theme.regular(12.5f), Theme.MUTED);
        row.add(name, BorderLayout.CENTER);
        row.add(right, BorderLayout.EAST);
        row.setAlignmentX(0f);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        return row;
    }
}
