package splitter.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import splitter.gui.widgets.Cell;
import splitter.gui.widgets.FlatTextField;
import splitter.gui.widgets.LineIcon;
import splitter.gui.widgets.ListView;
import splitter.gui.widgets.MonthSwitcher;
import splitter.gui.widgets.RoundedButton;
import splitter.gui.widgets.SegmentedControl;
import splitter.gui.widgets.StatCard;
import splitter.gui.widgets.Styles;
import splitter.model.Budget;
import splitter.model.LedgerEntry;
import splitter.model.Summary;

public class PersonalPage extends Page {
    private static final long serialVersionUID = 1L;
    private static final String ALL = "All categories";

    private MonthSwitcher month;
    private StatCard spentCard;
    private StatCard receivedCard;
    private StatCard leftCard;
    private StatCard budgetCard;
    private ListView<LedgerEntry> list;
    private SegmentedControl show;
    private JComboBox<String> category;
    private FlatTextField search;
    private boolean filling;

    public PersonalPage(final MainGUI gui) {
        super(gui);
        month = new MonthSwitcher(true);
        month.addActionListener(e -> refresh());
        final RoundedButton more = new RoundedButton("More", RoundedButton.Kind.SECONDARY, LineIcon.Shape.MORE);
        more.addActionListener(e -> {
            JPopupMenu menu = new JPopupMenu();
            menu.add(ListView.menuItem("Budgets", LineIcon.Shape.TARGET, false, () -> BudgetsDialog.open(gui)));
            menu.add(ListView.menuItem("Categories", LineIcon.Shape.TAG, false, () -> CategoriesDialog.open(gui)));
            menu.add(ListView.menuItem("Cash check", LineIcon.Shape.COINS, false, () -> CashCheckDialog.open(gui)));
            menu.addSeparator();
            boolean on = gui.getData().isIncludeGroupShares();
            menu.add(ListView.menuItem(on ? "Hide my group shares" : "Show my group shares",
                    on ? LineIcon.Shape.EYE_OFF : LineIcon.Shape.EYE, false, () -> {
                        gui.getData().setIncludeGroupShares(!gui.getData().isIncludeGroupShares());
                        gui.changed();
                        gui.setStatus(gui.getData().isIncludeGroupShares() ? "Group shares shown" : "Group shares hidden");
                    }));
            menu.show(more, 0, more.getHeight() + 4);
        });
        RoundedButton add = new RoundedButton("New entry", RoundedButton.Kind.PRIMARY, LineIcon.Shape.PLUS);
        add.addActionListener(e -> EntryDialog.create(gui));
        actions.add(month);
        actions.add(more);
        actions.add(add);

        spentCard = new StatCard("Spent");
        receivedCard = new StatCard("Received");
        leftCard = new StatCard("Left over");
        budgetCard = new StatCard("Budgets");

        list = new ListView<LedgerEntry>("No personal entries yet",
                "Track your own spending and money you receive, like allowance, with New entry.");
        list.column("Entry", 0, false, e -> Cell.item(e, e.getNote().isEmpty() ? e.getCategory() : e.getNote(), sub(e)))
                .column("Category", 190, false, e -> Cell.pill(e.getCategory(), Theme.categoryColor(e.getCategory())))
                .column("Date", 140, false, e -> Cell.muted(Format.date(e.getDate())))
                .column("Amount", 180, true, e -> e.getType() == LedgerEntry.Type.EXPENSE
                        ? Cell.money("- " + Theme.money(e.getCurrency(), e.getAmount()), Theme.TEXT)
                        : Cell.money("+ " + Theme.money(e.getCurrency(), e.getAmount()), Theme.GREEN))
                .sort("Date (newest first)", Comparator.comparing(LedgerEntry::getDate).reversed())
                .sort("Date (oldest first)", Comparator.comparing(LedgerEntry::getDate))
                .sort("Amount (high to low)", Comparator.comparingDouble(LedgerEntry::getAmount).reversed())
                .sort("Amount (low to high)", Comparator.comparingDouble(LedgerEntry::getAmount))
                .sort("Category (A to Z)", Comparator.comparing((LedgerEntry e) -> e.getCategory().toLowerCase()))
                .sort("Recently edited", Comparator.comparing(LedgerEntry::getModified).reversed())
                .customOrder((moving, before) -> gui.getData().moveEntries(moving, before))
                .action("Change category", LineIcon.Shape.LIST, false, items -> changeCategory(items))
                .action("Delete", LineIcon.Shape.TRASH, true, items -> delete(items))
                .colours(items -> gui.changed())
                .onOpen(items -> open(items.get(0)))
                .onChange(() -> gui.changed());

        show = new SegmentedControl("All", "Spent", "Received");
        show.addActionListener(e -> applyFilter());
        category = new JComboBox<String>();
        Styles.styleCombo(category);
        category.setPreferredSize(new Dimension(170, 38));
        category.addActionListener(e -> {
            if (!filling) {
                applyFilter();
            }
        });
        search = new FlatTextField("Search", 12);
        search.setPreferredSize(new Dimension(160, 38));
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        tools.setOpaque(false);
        tools.add(search);
        tools.add(show);
        tools.add(category);
        list.setToolbar(tools);

        add(statRow(spentCard, receivedCard, leftCard, budgetCard), BorderLayout.NORTH);
        add(list, BorderLayout.CENTER);
    }

    private String sub(LedgerEntry e) {
        if (e.isFromGroup()) {
            return "Your share in " + e.getGroupName();
        }
        String base = e.getType() == LedgerEntry.Type.EXPENSE ? "Spent" : "Received";
        return e.getRecurringId() != null ? base + "  \u00b7  repeats" : base;
    }

    private void open(LedgerEntry e) {
        if (e.isFromGroup()) {
            gui.showGroup(e.getGroup());
            return;
        }
        EntryDialog.edit(gui, e);
    }

    private List<LedgerEntry> own(List<LedgerEntry> items) {
        List<LedgerEntry> result = new ArrayList<LedgerEntry>();
        for (LedgerEntry e : items) {
            if (!e.isFromGroup()) {
                result.add(e);
            }
        }
        if (result.size() < items.size()) {
            Dialogs.info(gui, "Group shares are kept", "Your share of a group expense comes from the group itself. "
                    + "Change or delete it from the group's page." + (result.isEmpty() ? "" : " The other entries were updated."));
        }
        return result;
    }

    private void applyFilter() {
        final String mode = show.getSelected();
        final Object cat = category.getSelectedItem();
        final String text = search.getText().trim().toLowerCase();
        final YearMonth m = month.getMonth();
        list.setFilter(e -> {
            if (m != null && !YearMonth.from(e.getDate()).equals(m)) {
                return false;
            }
            if (mode.equals("Spent") && e.getType() != LedgerEntry.Type.EXPENSE) {
                return false;
            }
            if (mode.equals("Received") && e.getType() != LedgerEntry.Type.INCOME) {
                return false;
            }
            if (cat != null && !ALL.equals(cat) && !e.getCategory().equals(cat)) {
                return false;
            }
            return text.isEmpty() || (e.getNote() + " " + e.getCategory() + " "
                    + (e.getGroupName() == null ? "" : e.getGroupName())).toLowerCase().contains(text);
        });
        list.setEmptyText(m == null ? "No personal entries yet" : "Nothing in " + Format.month(m),
                m == null ? "Track your own spending and money you receive, like allowance, with New entry."
                        : "Use the arrows at the top to look at another month, or click the month for all time.");
    }

    private void changeCategory(List<LedgerEntry> selected) {
        final List<LedgerEntry> items = own(selected);
        if (items.isEmpty()) {
            return;
        }
        JPopupMenu menu = new JPopupMenu();
        for (final String c : gui.getData().getCategories()) {
            menu.add(ListView.menuItem(c, null, false, () -> gui.undoable("Moved " + items.size()
                    + (items.size() == 1 ? " entry" : " entries") + " to " + c, () -> {
                        for (LedgerEntry e : items) {
                            e.setCategory(c);
                        }
                    })));
        }
        java.awt.Point p = java.awt.MouseInfo.getPointerInfo().getLocation();
        javax.swing.SwingUtilities.convertPointFromScreen(p, this);
        menu.show(this, p.x, p.y);
    }

    private void delete(List<LedgerEntry> selected) {
        final List<LedgerEntry> items = own(selected);
        if (items.isEmpty()) {
            return;
        }
        gui.undoable("Deleted " + (items.size() == 1 ? "1 entry" : items.size() + " entries"), () -> {
            for (LedgerEntry e : items) {
                gui.getData().removeEntry(e);
            }
        });
    }

    @Override
    public String title() {
        return "Personal";
    }

    @Override
    public String subtitle() {
        return "Your own spending and money you receive" + (gui.getData().isIncludeGroupShares()
                ? ", plus your share of group expenses." : ".");
    }

    @Override
    public void refresh() {
        Summary s = gui.summary();
        YearMonth m = month.getMonth();
        String when = month.describe();
        Map<String, Double> spent = s.monthTotal(LedgerEntry.Type.EXPENSE, m);
        Map<String, Double> received = s.monthTotal(LedgerEntry.Type.INCOME, m);
        spentCard.setMoney(spent, Theme.TEXT, "Nothing");
        spentCard.setHint(capital(when));
        receivedCard.setMoney(received, Theme.GREEN, "Nothing");
        receivedCard.setHint(capital(when));
        Map<String, Double> left = new HashMap<String, Double>();
        for (Map.Entry<String, Double> e : received.entrySet()) {
            left.put(e.getKey(), e.getValue());
        }
        for (Map.Entry<String, Double> e : spent.entrySet()) {
            Double old = left.get(e.getKey());
            left.put(e.getKey(), (old == null ? 0 : old) - e.getValue());
        }
        Map<String, Double> ordered = new java.util.LinkedHashMap<String, Double>();
        boolean negative = false;
        for (String c : splitter.model.AppData.CURRENCIES) {
            if (left.containsKey(c) && Math.abs(left.get(c)) > 0.005) {
                ordered.put(c, left.get(c));
                negative |= left.get(c) < 0;
            }
        }
        leftCard.setMoney(ordered, negative ? Theme.RED : Theme.GREEN, "Nothing");
        leftCard.setHint(negative ? "Spent more than received" : "Received minus spent");

        YearMonth bm = m == null ? YearMonth.now() : m;
        int total = 0;
        int over = 0;
        int near = 0;
        for (Budget b : gui.getData().getBudgets()) {
            total++;
            double used = s.spentIn(b.getCategory(), b.getCurrency(), bm) / b.getLimit();
            if (used > 1.0001) {
                over++;
            } else if (used >= 0.8) {
                near++;
            }
        }
        if (total == 0) {
            budgetCard.setValue("Not set", Theme.MUTED);
            budgetCard.setHint("Add limits from More");
        } else {
            budgetCard.setValue((total - over) + " of " + total + " on track", over > 0 ? Theme.RED
                    : (near > 0 ? Theme.AMBER : Theme.GREEN));
            budgetCard.setHint(over > 0 ? over + " over the limit" : (near > 0 ? near + " close to the limit"
                    : "All under 80%"));
        }

        filling = true;
        Object selected = category.getSelectedItem();
        category.removeAllItems();
        category.addItem(ALL);
        for (String c : gui.getData().getCategories()) {
            category.addItem(c);
        }
        category.setSelectedItem(selected == null ? ALL : selected);
        if (category.getSelectedItem() == null) {
            category.setSelectedItem(ALL);
        }
        filling = false;
        list.setItems(s.personal());
        applyFilter();
    }

    private static String capital(String s) {
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
