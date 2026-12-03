package splitter.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;

import javax.swing.Box;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;

import splitter.gui.widgets.DateField;
import splitter.gui.widgets.FlatTextField;
import splitter.gui.widgets.LineIcon;
import splitter.gui.widgets.RoundedButton;
import splitter.gui.widgets.SegmentedControl;
import splitter.gui.widgets.Styles;
import splitter.model.AppData;
import splitter.model.LedgerEntry;
import splitter.model.RecurringRule;

public class EntryDialog {

    private static boolean presetRepeat;

    public static void create(MainGUI gui) {
        show(gui, null);
    }

    public static void createRepeating(MainGUI gui) {
        presetRepeat = true;
        show(gui, null);
    }

    public static void edit(MainGUI gui, LedgerEntry entry) {
        show(gui, entry);
    }

    private static void show(final MainGUI gui, final LedgerEntry entry) {
        final AppData data = gui.getData();
        final SegmentedControl type = new SegmentedControl("Spent", "Received");
        final FlatTextField amount = new FlatTextField("0.00", 10);
        final JComboBox<String> currency = new JComboBox<String>(AppData.CURRENCIES);
        Styles.styleCombo(currency);
        final JComboBox<String> category = new JComboBox<String>(data.getCategories().toArray(new String[0]));
        Styles.styleCombo(category);
        final FlatTextField note = new FlatTextField("What was it? (optional)", 24);
        final DateField date = new DateField(entry == null ? LocalDate.now() : entry.getDate());
        final SegmentedControl repeat = Format.repeatControl();
        if (presetRepeat) {
            repeat.setSelected("Monthly");
            presetRepeat = false;
        }
        if (entry != null) {
            type.setSelected(entry.getType() == LedgerEntry.Type.EXPENSE ? "Spent" : "Received");
            amount.setText(String.format("%.2f", entry.getAmount()));
            currency.setSelectedItem(entry.getCurrency());
            category.setSelectedItem(entry.getCategory());
            note.setText(entry.getNote());
        }

        JPanel body = PersonDialog.column();
        JPanel typeWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        typeWrap.setOpaque(false);
        typeWrap.add(type);
        body.add(PersonDialog.left(typeWrap));
        body.add(Box.createVerticalStrut(18));
        JPanel row = new JPanel(new GridLayout(1, 2, 16, 0));
        row.setOpaque(false);
        row.add(field("Amount", amount));
        row.add(field("Currency", currency));
        body.add(PersonDialog.left(row));
        body.add(Box.createVerticalStrut(16));
        JPanel row2 = new JPanel(new GridLayout(1, 2, 16, 0));
        row2.setOpaque(false);
        row2.add(field("Category", category));
        row2.add(field("Date", date));
        body.add(PersonDialog.left(row2));
        body.add(Box.createVerticalStrut(16));
        body.add(PersonDialog.left(field("Note", note)));
        if (entry == null) {
            body.add(Box.createVerticalStrut(16));
            body.add(PersonDialog.left(Theme.fieldLabel("Repeat")));
            JPanel repeatWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            repeatWrap.setOpaque(false);
            repeatWrap.add(repeat);
            body.add(PersonDialog.left(repeatWrap));
        } else if (entry.getRecurringId() != null) {
            body.add(Box.createVerticalStrut(14));
            body.add(PersonDialog.left(Theme.label("Made by a repeating item. To change future ones, open Repeating.",
                    Theme.regular(12.5f), Theme.MUTED)));
        }

        JComponent leftFooter = null;
        if (entry != null) {
            final RoundedButton delete = new RoundedButton("Delete", RoundedButton.Kind.QUIET_DANGER, LineIcon.Shape.TRASH)
                    .small();
            delete.addActionListener(e -> {
                Dialogs.closeWindowOf(delete);
                gui.undoable("Deleted entry", () -> gui.getData().removeEntry(entry));
            });
            leftFooter = delete;
        }
        boolean ok = Dialogs.edit(gui, entry == null ? "New entry" : "Edit entry",
                entry == null ? "Money you spent or received yourself." : null, body,
                entry == null ? "Add entry" : "Save", leftFooter, () -> {
                    double value = Theme.parseNumber(amount.getText(), "the amount");
                    LedgerEntry.Type t = type.getSelected().equals("Spent") ? LedgerEntry.Type.EXPENSE
                            : LedgerEntry.Type.INCOME;
                    String cur = (String) currency.getSelectedItem();
                    String cat = (String) category.getSelectedItem();
                    if (entry == null) {
                        LedgerEntry made = new LedgerEntry(t, cat, value, cur, date.getDate(), note.getText());
                        data.addEntry(made);
                        RecurringRule.Frequency f = Format.frequency(repeat.getSelected());
                        if (f != null) {
                            data.addRepeating(made, f);
                            data.runRecurring(LocalDate.now());
                        }
                    } else {
                        entry.update(t, cat, value, cur, date.getDate(), note.getText());
                    }
                });
        if (ok) {
            gui.changed();
        }
    }

    private static JPanel field(String label, JComponent input) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(Theme.fieldLabel(label), BorderLayout.NORTH);
        p.add(input, BorderLayout.CENTER);
        return p;
    }
}
