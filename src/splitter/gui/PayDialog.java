package splitter.gui;

import java.awt.GridLayout;
import java.time.LocalDate;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;

import splitter.gui.widgets.DateField;
import splitter.gui.widgets.FlatTextField;

public class PayDialog {

    public interface Save {
        void save(double amount, LocalDate date) throws Exception;
    }

    public static boolean show(MainGUI gui, String title, String description, String currency, final double max,
            double initial, LocalDate date, String okText, final Save save) {
        final FlatTextField amount = new FlatTextField("0.00", 10).withPrefix(currency);
        amount.setText(String.format("%.2f", initial));
        final DateField dateField = new DateField(date);
        JPanel body = PersonDialog.column();
        JLabel desc = Theme.label("<html><div style='width:380px'>" + description + "</div></html>", Theme.regular(13.5f),
                Theme.TEXT);
        body.add(PersonDialog.left(desc));
        body.add(Box.createVerticalStrut(18));
        JPanel row = new JPanel(new GridLayout(1, 2, 16, 0));
        row.setOpaque(false);
        JPanel a = PersonDialog.column();
        a.add(PersonDialog.left(Theme.fieldLabel("Amount paid")));
        a.add(PersonDialog.left(amount));
        JPanel d = PersonDialog.column();
        d.add(PersonDialog.left(Theme.fieldLabel("Date")));
        d.add(PersonDialog.left(dateField));
        row.add(a);
        row.add(d);
        body.add(PersonDialog.left(row));
        JLabel hint = Theme.label("The full amount is filled in. Type a smaller amount for a part payment (up to "
                + Theme.money(currency, max) + ").", Theme.regular(12.5f), Theme.MUTED);
        hint.setBorder(BorderFactory.createEmptyBorder(10, 1, 0, 0));
        body.add(PersonDialog.left(hint));
        amount.selectAll();

        return Dialogs.edit(gui, title, null, body, okText, null, () -> {
            double value = Theme.parseNumber(amount.getText(), "the amount");
            if (value <= 0) {
                throw new IllegalArgumentException("The amount paid must be greater than zero.");
            }
            if (value > max + 0.005) {
                throw new IllegalArgumentException("That's more than the " + Theme.money(currency, max)
                        + " that's left. Enter " + String.format("%.2f", max) + " or less.");
            }
            save.save(value, dateField.getDate());
        });
    }
}
