package splitter.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JPanel;

import splitter.gui.widgets.FlatTextField;
import splitter.gui.widgets.LineIcon;
import splitter.gui.widgets.RoundedButton;
import splitter.gui.widgets.Styles;
import splitter.model.AppData;
import splitter.model.Budget;

public class BudgetsDialog {

    public static void open(final MainGUI gui) {
        final JDialog d = new JDialog(gui, "Budgets", JDialog.DEFAULT_MODALITY_TYPE);
        final JPanel rows = PersonDialog.column();
        final JComboBox<String> category = new JComboBox<String>(gui.getData().getCategories().toArray(new String[0]));
        Styles.styleCombo(category);
        final FlatTextField amount = new FlatTextField("Monthly limit", 9);
        final JComboBox<String> currency = new JComboBox<String>(AppData.CURRENCIES);
        Styles.styleCombo(currency);
        final Runnable[] fill = new Runnable[1];
        fill[0] = () -> {
            rows.removeAll();
            final AppData data = gui.getData();
            if (data.getBudgets().isEmpty()) {
                rows.add(PersonDialog.left(Theme.label("No budgets yet. Add one below.", Theme.regular(13), Theme.MUTED)));
            }
            for (final Budget b : data.getBudgets()) {
                JPanel row = new JPanel(new BorderLayout(10, 0));
                row.setOpaque(false);
                row.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.DIVIDER),
                        BorderFactory.createEmptyBorder(6, 2, 6, 0)));
                row.add(Theme.label(b.getCategory(), Theme.medium(13.5f), Theme.TEXT), BorderLayout.WEST);
                row.add(Theme.label(Theme.money(b.getCurrency(), b.getLimit()) + " a month", Theme.regular(13),
                        Theme.MUTED), BorderLayout.CENTER);
                RoundedButton edit = new RoundedButton("", RoundedButton.Kind.GHOST, LineIcon.Shape.EDIT).iconOnly("Change");
                edit.setFocusable(false);
                edit.addActionListener(e -> {
                    category.setSelectedItem(b.getCategory());
                    currency.setSelectedItem(b.getCurrency());
                    amount.setText(String.format("%.2f", b.getLimit()));
                    amount.requestFocusInWindow();
                    amount.selectAll();
                });
                RoundedButton remove = new RoundedButton("", RoundedButton.Kind.QUIET_DANGER, LineIcon.Shape.TRASH)
                        .iconOnly("Remove");
                remove.setFocusable(false);
                remove.addActionListener(e -> {
                    data.removeBudget(b);
                    fill[0].run();
                    gui.changed();
                });
                JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
                btns.setOpaque(false);
                btns.add(edit);
                btns.add(remove);
                row.add(btns, BorderLayout.EAST);
                row.setAlignmentX(0f);
                rows.add(row);
            }
            rows.revalidate();
            rows.repaint();
            Dialogs.relayout(d);
        };

        RoundedButton save = new RoundedButton("Save", RoundedButton.Kind.SECONDARY, LineIcon.Shape.PLUS);
        save.addActionListener(e -> {
            try {
                gui.getData().setBudget((String) category.getSelectedItem(), (String) currency.getSelectedItem(),
                        Theme.parseNumber(amount.getText(), "a monthly limit"));
                amount.setText("");
                fill[0].run();
                gui.changed();
            } catch (Exception ex) {
                Dialogs.error(d, ex.getMessage());
            }
        });
        JPanel addRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        addRow.setOpaque(false);
        category.setPreferredSize(new Dimension(150, 40));
        currency.setPreferredSize(new Dimension(90, 40));
        addRow.add(category);
        addRow.add(amount);
        addRow.add(currency);
        addRow.add(save);

        JPanel body = PersonDialog.column();
        javax.swing.JScrollPane sp = Styles.scroll(rows);
        sp.setPreferredSize(new Dimension(470, 220));
        sp.setAlignmentX(0f);
        body.add(sp);
        body.add(Box.createVerticalStrut(16));
        body.add(PersonDialog.left(Theme.fieldLabel("Add or change a budget")));
        body.add(PersonDialog.left(addRow));

        RoundedButton done = new RoundedButton("Done", RoundedButton.Kind.PRIMARY);
        done.addActionListener(e -> d.dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(done);
        Dialogs.decorate(d, "Monthly budgets", "A spending limit per category, reset every month.", body, footer);
        d.getRootPane().setDefaultButton(save);
        fill[0].run();
        Dialogs.present(d);
    }
}
