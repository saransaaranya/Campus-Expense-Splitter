package splitter.gui;

import java.awt.GridLayout;
import java.time.LocalDate;

import javax.swing.Box;
import javax.swing.JComboBox;
import javax.swing.JPanel;

import splitter.gui.widgets.DateField;
import splitter.gui.widgets.FlatTextField;
import splitter.gui.widgets.Styles;
import splitter.model.AppData;
import splitter.model.LedgerEntry;

public class CashCheckDialog {

    public static void open(final MainGUI gui) {
        final AppData data = gui.getData();
        final FlatTextField start = new FlatTextField("0.00", 10);
        final FlatTextField now = new FlatTextField("0.00", 10);
        final JComboBox<String> currency = new JComboBox<String>(AppData.CURRENCIES);
        Styles.styleCombo(currency);
        final JComboBox<String> category = new JComboBox<String>(data.getCategories().toArray(new String[0]));
        Styles.styleCombo(category);
        category.setSelectedItem(AppData.FALLBACK_CATEGORY);
        final DateField date = new DateField(LocalDate.now());

        JPanel body = PersonDialog.column();
        body.add(PersonDialog.left(Theme.label("<html><div style='width:400px'>Cash is hard to log item by item. Count "
                + "what you had at the start and what you have now, and the difference is added as one entry, so your "
                + "totals stay honest.</div></html>", Theme.regular(13), Theme.MUTED)));
        body.add(Box.createVerticalStrut(18));
        JPanel row = new JPanel(new GridLayout(1, 3, 14, 0));
        row.setOpaque(false);
        row.add(GoalDialog.field("Cash at the start", start));
        row.add(GoalDialog.field("Cash now", now));
        row.add(GoalDialog.field("Currency", currency));
        body.add(PersonDialog.left(row));
        body.add(Box.createVerticalStrut(16));
        JPanel row2 = new JPanel(new GridLayout(1, 2, 14, 0));
        row2.setOpaque(false);
        row2.add(GoalDialog.field("Category", category));
        row2.add(GoalDialog.field("Date", date));
        body.add(PersonDialog.left(row2));

        final String[] result = { "" };
        Object snap = gui.checkpoint();
        if (Dialogs.edit(gui, "Cash check", null, body, "Add entry", null, () -> {
            double a = Theme.parseNumber(start.getText(), "the starting cash");
            double b = Theme.parseNumber(now.getText(), "the cash you have now");
            if (a < 0 || b < 0) {
                throw new IllegalArgumentException("Cash amounts can't be negative.");
            }
            double diff = a - b;
            if (Math.abs(diff) < 0.005) {
                throw new IllegalArgumentException("Both amounts are the same, so there's nothing to add.");
            }
            String cur = (String) currency.getSelectedItem();
            if (diff > 0) {
                data.addEntry(new LedgerEntry(LedgerEntry.Type.EXPENSE, (String) category.getSelectedItem(), diff, cur,
                        date.getDate(), "Cash spent (not logged)"));
                result[0] = "Added " + Theme.money(cur, diff) + " of cash spending";
            } else {
                data.addEntry(new LedgerEntry(LedgerEntry.Type.INCOME, (String) category.getSelectedItem(), -diff, cur,
                        date.getDate(), "Cash received (not logged)"));
                result[0] = "Added " + Theme.money(cur, -diff) + " of cash received";
            }
        })) {
            gui.committed(result[0], snap);
        }
    }
}
